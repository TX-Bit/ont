package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    public static final String EXTRA_DEVICE_NAME = "deviceName";

    Button buttonNotes;
    Button buttonManual;
    Button buttonCheckList;
    Button buttonInstallation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Ei tehdä mitään – swipe back estetty
            }
        });


        buttonNotes = findViewById(R.id.buttonNotes);
        buttonManual = findViewById(R.id.buttonManual);
        buttonCheckList = findViewById(R.id.buttonCheckList);
        buttonInstallation = findViewById(R.id.buttonInstallation);

        // Aina näkyvät napit
        buttonManual.setOnClickListener(v -> {
            Intent intent = new Intent(MenuActivity.this, PDFview.class);
            intent.putExtra(PDFview.EXTRA_PDF_NAME, "6337a_manual.pdf");
            startActivity(intent);
        });

        buttonNotes.setOnClickListener(v -> {
            Intent intent = new Intent(MenuActivity.this, PDFview.class);
            intent.putExtra(PDFview.EXTRA_PDF_NAME, "6337a_notes.pdf");
            startActivity(intent);
        });

        buttonCheckList.setOnClickListener(v -> {


        });

        String deviceName = getIntent().getStringExtra(EXTRA_DEVICE_NAME);

        if ("Z4V7H 335-11Z-M20".equalsIgnoreCase(deviceName) ||
                "6337a".equalsIgnoreCase(deviceName)) {

            buttonInstallation.setVisibility(Button.VISIBLE);
            buttonInstallation.setOnClickListener(v -> {
                Intent intent = new Intent(MenuActivity.this, Satron.class);
                startActivity(intent);
            });
        } else {
            buttonInstallation.setVisibility(Button.GONE);
        }

    }
}

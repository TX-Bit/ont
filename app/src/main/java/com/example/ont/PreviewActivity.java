package com.example.ont;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.firestore.FirebaseFirestore;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.util.UnstableApi;

import com.bumptech.glide.Glide;
import com.example.ont.addnewdevice.AskInfo;
import com.example.ont.database.Device;
import com.google.firebase.firestore.FirebaseFirestore;

public class PreviewActivity extends AppCompatActivity {
    private TextView textType, textMake, textModel, textNotes;

    private ImageView imageView;
    private String type, make, model, imagePath, manualLink, notesLink;

    @SuppressLint("SetTextI18n")
    @OptIn(markerClass = UnstableApi.class)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preview);

        textType = findViewById(R.id.textType);
        textMake = findViewById(R.id.textMake);
        textModel = findViewById(R.id.textModel);
        textNotes = findViewById(R.id.textNotes);
        imageView = findViewById(R.id.imageView);

        Button acceptButton = findViewById(R.id.acceptButton);
        Button backButton = findViewById(R.id.backButton);
        Button cancelButton = findViewById(R.id.cancelButton);

        // Retrieve data from Intent
        Intent intent = getIntent();
        type = intent.getStringExtra("type");
        make = intent.getStringExtra("make");
        model = intent.getStringExtra("model");
        imagePath = intent.getStringExtra("imagePath");
        manualLink = intent.getStringExtra("manualLink");
        notesLink = intent.getStringExtra("notesLink");

        // Display data
        textType.setText("Type: " + type);
        textMake.setText("Make: " + make);
        textModel.setText("Model: " + model);
        if (notesLink != null && !notesLink.isEmpty()) {
            textNotes.setText("Notes: " + notesLink);
            textNotes.setVisibility(View.VISIBLE);
        } else {
            textNotes.setVisibility(View.GONE);
        }

        Glide.with(this)
                .load(imagePath)
                .into(imageView);

        acceptButton.setOnClickListener(v -> {
            androidx.media3.common.util.Log.d("PreviewActivity", "Accept button clicked."); // LOKI
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            Device device = new Device();

            device.setType(type);
            device.setMake(make);
            device.setModel(model);
            device.setPicture(imagePath);
            device.setManual(manualLink);
            device.setNotes(notesLink);



            // ... (device-olion täyttö) ...
            androidx.media3.common.util.Log.d("PreviewActivity", "Device object created: Type=" + device.getType() + ", Make=" + device.getMake());

            db.collection("devices")
                    .add(device)
                    .addOnSuccessListener(documentReference -> {
                        androidx.media3.common.util.Log.d("PreviewActivity", "Device saved successfully! Document ID: " + documentReference.getId());
                        Toast.makeText(this, "Device saved to Firebase", Toast.LENGTH_SHORT).show();
                        Intent mainIntent = new Intent(PreviewActivity.this, MainActivity.class);
                        startActivity(mainIntent);
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error saving device: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        androidx.media3.common.util.Log.e("PreviewActivity", "Error saving device to Firebase", e);
                    });
        });


        backButton.setOnClickListener(v -> {
            Intent backIntent = new Intent(this, AskInfo.class);
            startActivity(backIntent);
            finish();
        });

        cancelButton.setOnClickListener(v -> {
            showConfirmationDialog();
        });

    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("Cancel the process and return to main menu?");
        builder.setPositiveButton("YES", (dialog, which) -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("NO", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

}

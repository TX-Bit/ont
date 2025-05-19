package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;

public class AskInfo extends AppCompatActivity {
    private EditText editName, editMake, editModel;
    private ImageView deviceImageView;
    private Button cancelButton, backButton, nextButton;
    private Button buttonAddManual, buttonAddOtherFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_askinfo);

        editName = findViewById(R.id.editName);
        editMake = findViewById(R.id.editMake);
        editModel = findViewById(R.id.editModel);
        deviceImageView = findViewById(R.id.deviceImageView);
        cancelButton = findViewById(R.id.cancelButton);
        cancelButton.setOnClickListener(v -> showConfirmationDialog());
        backButton = findViewById(R.id.backButton);
        backButton .setOnClickListener(v -> {
            Intent intent = new Intent(AskInfo.this, FirebaseImageViewerActivity.class);
            startActivity(intent);
        });

        nextButton = findViewById(R.id.nextButton);
        buttonAddManual = findViewById(R.id.buttonAddManual);
        buttonAddOtherFile = findViewById(R.id.buttonAddOtherFile);

        // Hae imageUrl intentistä ja näytä Glide:lla
        String imageUrl = getIntent().getStringExtra("imageUrl");
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .centerInside()
                    .into(deviceImageView);
        }

        buttonAddManual.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setHint("Paste manual PDF link here");
            new android.app.AlertDialog.Builder(this)
                .setTitle("Add manual (PDF)")
                .setView(input)
                .setPositiveButton("OK", (dialog, which) -> {
                    String link = input.getText().toString().trim();
                    if (!link.isEmpty()) {
                        Toast.makeText(this, "Manual link saved", Toast.LENGTH_SHORT).show();
                        // Tallenna linkki muuttujaan/käytä sitä tarpeen mukaan
                    } else {
                        Toast.makeText(this, "No link given", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
        });

        buttonAddOtherFile.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setHint("Paste other file PDF link here");
            new android.app.AlertDialog.Builder(this)
                .setTitle("Add other file (PDF)")
                .setView(input)
                .setPositiveButton("OK", (dialog, which) -> {
                    String link = input.getText().toString().trim();
                    if (!link.isEmpty()) {
                        Toast.makeText(this, "Other file link saved", Toast.LENGTH_SHORT).show();
                        // Tallenna linkki muuttujaan/käytä sitä tarpeen mukaan
                    } else {
                        Toast.makeText(this, "No link given", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
        });
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("Cancel the process and return to main menu?");
        builder.setPositiveButton("YES", (dialog, which) -> {
            Intent intent = new Intent(AskInfo.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("NO", (dialog, which) -> {
            dialog.dismiss();
        });
        builder.show();
    }
}


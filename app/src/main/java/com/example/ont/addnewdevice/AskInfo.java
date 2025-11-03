package com.example.ont.addnewdevice;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.ont.MainActivity;
import com.example.ont.R;
import com.google.firebase.firestore.FirebaseFirestore;

public class AskInfo extends AppCompatActivity {
    private EditText editType, editMake, editModel;
    private String manualLink = null;
    private String notesLink = null;
    private FirebaseFirestore db;
    private String folderName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_askinfo);

        db = FirebaseFirestore.getInstance();

        editType = findViewById(R.id.editType);
        editMake = findViewById(R.id.editMake);
        editModel = findViewById(R.id.editModel);
        ImageView deviceImageView = findViewById(R.id.deviceImageView);

        editType.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editMake.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editModel.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        @SuppressLint("UnsafeIntentLaunch") Intent intent = getIntent();
        String imagePath = intent.getStringExtra("imageUrl");
        folderName = intent.getStringExtra("folderName");

        if (imagePath != null) {
            Glide.with(this)
                    .load(imagePath)
                    .into(deviceImageView);
        } else {
            Toast.makeText(this, "No image provided", Toast.LENGTH_SHORT).show();
        }

        Button cancelButton = findViewById(R.id.cancelButton);
        cancelButton.setOnClickListener(v -> showConfirmationDialog());

        Button backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> {
            Intent backIntent = new Intent(AskInfo.this, MainActivity.class);
            startActivity(backIntent);
        });

        Button nextButton = findViewById(R.id.nextButton);
        nextButton.setOnClickListener(v -> {
            String type = capitalizeFirstLetter(editType.getText().toString().trim());
            String make = capitalizeFirstLetter(editMake.getText().toString().trim());
            String model = capitalizeFirstLetter(editModel.getText().toString().trim());

            if (type.isEmpty() || make.isEmpty() || model.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Jos folderName on saatavilla, käytä sitä imageId:na

            if (folderName != null) {
                Intent previewIntent = new Intent(AskInfo.this, PreviewActivity.class);
                previewIntent.putExtra("type", type);
                previewIntent.putExtra("make", make);
                previewIntent.putExtra("model", model);
                previewIntent.putExtra("imagePath", imagePath);
                previewIntent.putExtra("manualLink", manualLink);
                previewIntent.putExtra("notesLink", notesLink);
                previewIntent.putExtra("imageId", folderName);
                startActivity(previewIntent);
            } else {
                getNextImageIdAndStartPreview(type, make, model, imagePath, manualLink, notesLink);
            }
        });

        Button buttonAddManual = findViewById(R.id.buttonAddManual);
        Button buttonAddOtherFile = findViewById(R.id.buttonAddOtherFile);

        // Manuaalit lisätään linkkeinä

        buttonAddManual.setOnClickListener(v -> showInputDialog("Add manual (PDF)", "Paste manual PDF link here", "manual"));
        buttonAddOtherFile.setOnClickListener(v -> showInputDialog("Add other file (PDF)", "Paste other file PDF link here", "notes"));

    }

    private void getNextImageIdAndStartPreview(String type, String make, String model, String imagePath, String manualLink, String notesLink) {
        String generatedId = db.collection("devices").document().getId();

        Intent previewIntent = new Intent(AskInfo.this, PreviewActivity.class);
        previewIntent.putExtra("type", type);
        previewIntent.putExtra("make", make);
        previewIntent.putExtra("model", model);
        previewIntent.putExtra("imagePath", imagePath);
        previewIntent.putExtra("manualLink", manualLink);
        previewIntent.putExtra("notesLink", notesLink);
        previewIntent.putExtra("imageId", generatedId);
        startActivity(previewIntent);
    }


    private void showInputDialog(String title, String hint, String type) {
        EditText input = new EditText(this);
        input.setHint(hint);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("OK", (dialog, which) -> {
                    String link = input.getText().toString().trim();
                    if (!link.isEmpty()) {
                        if (type.equals("manual")) {
                            manualLink = link;
                        } else if (type.equals("notes")) {
                            notesLink = link;
                        }
                        Toast.makeText(this, title + " link saved: " + link, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "No link given", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Ensimmäisen kirjaimen isoksi, muut pieniksi
    private String capitalizeFirstLetter(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return input.substring(0, 1).toUpperCase() + input.substring(1).toLowerCase();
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


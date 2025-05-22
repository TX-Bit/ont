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
import androidx.room.Room;

import com.bumptech.glide.Glide;
import com.example.ont.MainActivity;
import com.example.ont.PreviewActivity;
import com.example.ont.R;
import com.example.ont.database.AppDatabase;
import com.example.ont.database.Device;

public class AskInfo extends AppCompatActivity {
    private EditText editName, editMake, editModel;
    private String PDFtype;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_askinfo);

        editName = findViewById(R.id.editName);
        editMake = findViewById(R.id.editMake);
        editModel = findViewById(R.id.editModel);
        ImageView deviceImageView = findViewById(R.id.deviceImageView);

        // Asetetaan näppäimistö aloittamaan isoilla kirjaimilla
        editName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editMake.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editModel.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        @SuppressLint("UnsafeIntentLaunch") Intent intent = getIntent();
        String imagePath = intent.getStringExtra("imageUrl");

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
            String name = capitalizeFirstLetter(editName.getText().toString().trim());
            String make = capitalizeFirstLetter(editMake.getText().toString().trim());
            String model = capitalizeFirstLetter(editModel.getText().toString().trim());

            if (name.isEmpty() || make.isEmpty() || model.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            AppDatabase db = Room.databaseBuilder(getApplicationContext(),
                            AppDatabase.class, "devices.db")
                    .fallbackToDestructiveMigration()
                    .build();

            new Thread(() -> {
                try {
                    Device device = new Device();
                    device.setMake(make);
                    device.setModel(model);
                    device.setType(name);
                    device.setWebpage("www.example.com");
                    device.setPicture(imagePath);

                    long deviceId = db.deviceDao().insert(device);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Device saved successfully", Toast.LENGTH_SHORT).show();

                        // Navigate to PreviewActivity
                        Intent previewIntent = new Intent(AskInfo.this, PreviewActivity.class);
                        previewIntent.putExtra("deviceId", deviceId);
                        startActivity(previewIntent);

                        // Finish current activity to prevent returning
                        finish();
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this, "Error saving device: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            }).start();
        });

        Button buttonAddManual = findViewById(R.id.buttonAddManual);
        Button buttonAddOtherFile = findViewById(R.id.buttonAddOtherFile);

        buttonAddManual.setOnClickListener(v -> showInputDialog("Add manual (PDF)", "Paste manual PDF link here", PDFtype = "manual"));
        buttonAddOtherFile.setOnClickListener(v -> showInputDialog("Add other file (PDF)", "Paste other file PDF link here", PDFtype = "notes"));
    }

    private void showInputDialog(String title, String hint, String PDFtype) {
        EditText input = new EditText(this);
        input.setHint(hint);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("OK", (dialog, which) -> {
                    String link = input.getText().toString().trim();
                    if (!link.isEmpty()) {
                        if (PDFtype.equals("manual")) {
                            Device device = new Device();
                            device.setManual(link);
                        } else if (PDFtype.equals("notes")) {
                            Device device = new Device();
                            device.setNotes(link);
                        }

                        Toast.makeText(this, title + " link saved", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "No link given", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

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
            Intent intent = new Intent(AskInfo.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("NO", (dialog, which) -> dialog.dismiss());
        builder.show();
    }
}
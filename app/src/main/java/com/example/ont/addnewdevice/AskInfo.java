package com.example.ont.addnewdevice;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_askinfo);

        editName = findViewById(R.id.editName);
        editMake = findViewById(R.id.editMake);
        editModel = findViewById(R.id.editModel);
        ImageView deviceImageView = findViewById(R.id.deviceImageView);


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
          //  Intent intent = new Intent(AskInfo.this, FirebaseImageViewerActivity.class);
            startActivity(intent);
        });

        Button nextButton = findViewById(R.id.nextButton);
        nextButton.setOnClickListener(v -> {
            String name = editName.getText().toString().trim();
            String make = editMake.getText().toString().trim();
            String model = editModel.getText().toString().trim();

            if (name.isEmpty() || make.isEmpty() || model.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            AppDatabase db = Room.databaseBuilder(getApplicationContext(),
                    AppDatabase.class, "device-database").build();

            new Thread(() -> {
                Device device = new Device();
                device.setMake(make);
                device.setModel(model);
                device.picture = imagePath;
                device.manual = "http://example.com/manual.pdf";
                device.notes = "Laitteen muistiinpanot";

                long deviceId = db.deviceDao().insert(device); // Ensure insert() returns long

                runOnUiThread(() -> {
                    Toast.makeText(this, "Device saved successfully", Toast.LENGTH_SHORT).show();

                    // Navigate to PreviewActivity
                    Intent previewIntent = new Intent(AskInfo.this, PreviewActivity.class);
                    previewIntent.putExtra("deviceId", deviceId); // Pass the device ID
                    startActivity(previewIntent);
                });
            }).start();
        });

        Button buttonAddManual = findViewById(R.id.buttonAddManual);
        Button buttonAddOtherFile = findViewById(R.id.buttonAddOtherFile);

        buttonAddManual.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setHint("Paste manual PDF link here");
            new AlertDialog.Builder(this)
                    .setTitle("Add manual (PDF)")
                    .setView(input)
                    .setPositiveButton("OK", (dialog, which) -> {
                        String link = input.getText().toString().trim();
                        if (!link.isEmpty()) {
                            Toast.makeText(this, "Manual link saved", Toast.LENGTH_SHORT).show();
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
            new AlertDialog.Builder(this)
                    .setTitle("Add other file (PDF)")
                    .setView(input)
                    .setPositiveButton("OK", (dialog, which) -> {
                        String link = input.getText().toString().trim();
                        if (!link.isEmpty()) {
                            Toast.makeText(this, "Other file link saved", Toast.LENGTH_SHORT).show();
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
        builder.setNegativeButton("NO", (dialog, which) -> dialog.dismiss());
        builder.show();
    }
}
package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.room.Room;

import com.bumptech.glide.Glide;
import com.example.ont.addnewdevice.AskInfo;
import com.example.ont.database.AppDatabase;
import com.example.ont.database.Device;

public class PreviewActivity extends AppCompatActivity {
    private TextView textType, textMake, textModel, textNotes;
    private ImageView imageView;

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

        // Get the device ID from the Intent
        long deviceId = getIntent().getLongExtra("deviceId", -1);
        if (deviceId == -1) {
            Toast.makeText(this, "Invalid device ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Fetch data from the database
        AppDatabase db = Room.databaseBuilder(getApplicationContext(),
                AppDatabase.class, "devices.db").build();

        new Thread(() -> {
            Device device = db.deviceDao().getDeviceById((int) deviceId);
            if (device != null) {
                runOnUiThread(() -> {
                    textType.setText("Type: " + device.getType());
                    textMake.setText("Make: " + device.getMake());
                    textModel.setText("Model: " + device.getModel());
                    textNotes.setText("Notes: " + device.getNotes());

                    // Load image using Glide
                    Glide.with(this)
                            .load(device.getPicture())
                            .into(imageView);
                });
            } else {
                runOnUiThread(() -> Toast.makeText(this, "No device found", Toast.LENGTH_SHORT).show());
            }
        }).start();

        acceptButton.setOnClickListener(v -> {
            Toast.makeText(this, "Device accepted", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(PreviewActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        backButton.setOnClickListener(v -> {
            Intent intent = new Intent(PreviewActivity.this, AskInfo.class);
            startActivity(intent);
            finish();
        });
    }

    private AlertDialog.Builder getBuilder() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("Cancel the process and return to main menu?");
        builder.setPositiveButton("YES", (dialog, which) -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("NO", (dialog, which) -> dialog.dismiss());
        return builder;
    }
}
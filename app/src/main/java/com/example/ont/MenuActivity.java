package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ont.database.Device;

public class MenuActivity extends AppCompatActivity {

    public static final String EXTRA_DEVICE_NAME = "deviceName";

    Button buttonNotes;
    Button buttonManual;
    Button buttonCheckList;
    Button buttonInstallation;
    String make, model, type;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);


        Device device = (Device) getIntent().getSerializableExtra("device"); // Retrieve the Device object

        if (device != null) {
            String make = device.getMake();
            String model = device.getModel();
            String type = device.getType();
            String picture = device.getPicture();
            String notes = device.getNotes();
            String manual = device.getManual();

        }


        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Ei tehdä mitään – swipe back estetty
            }
        });


        if (device != null) {
            // Set the text values from the Device object
            TextView titleDevice = findViewById(R.id.titleDevice);
            TextView titleSubTitle = findViewById(R.id.titleSubTitle);
            TextView deviceModel = findViewById(R.id.deviceModel);

            titleDevice.setText(device.getMake()); // Set "make" to titleDevice
            titleSubTitle.setText(device.getType()); // Set "type" to titleSubTitle
            deviceModel.setText(device.getModel()); // Set "model" to deviceModel
        }

        buttonNotes = findViewById(R.id.buttonNotes);
        buttonManual = findViewById(R.id.buttonManual);
        buttonCheckList = findViewById(R.id.buttonCheckList);
        buttonInstallation = findViewById(R.id.buttonInstallation);

        // Aina näkyvät napit
        buttonManual.setOnClickListener(v -> {
            Toast.makeText(this, "Opening manual..." + device.getManual(), Toast.LENGTH_SHORT).show();


            if (device != null && device.getManual() != null) {
                Intent intent = new Intent(MenuActivity.this, PDFview.class);
                intent.putExtra(PDFview.EXTRA_PDF_URL, device.getManual());
                Toast.makeText(this, "Opening manual..." + device.getManual(), Toast.LENGTH_SHORT).show();
                startActivity(intent);

            } else {
                Toast.makeText(MenuActivity.this, "Manual not available", Toast.LENGTH_SHORT).show();
            }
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

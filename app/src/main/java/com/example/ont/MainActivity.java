package com.example.ont;

import com.example.ont.database.AppDatabase;
import com.example.ont.database.Device;
import com.example.ont.database.DeviceAdapter;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

import com.example.ont.addnewdevice.AddNewDeviceActivity;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private Interpreter tflite;
    private List<String> labels;
    private TextView resultTextView;

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    Bitmap imageBitmap = (Bitmap) extras.get("data");
                    classifyImage(imageBitmap);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Do nothing – swipe back disabled
            }
        });

        // Load model and other initializations
        try {
            tflite = new Interpreter(loadModelFile());
            labels = LabelReader.loadLabels(getAssets().open("labels.txt"));
        } catch (IOException e) {
            Log.e("MainActivity", "Error loading model", e);
        }

        // Button listeners
        Button buttonSelectFromList = findViewById(R.id.buttonSelectFromList);
        buttonSelectFromList.setOnClickListener(v -> showDeviceListDialog());

        Button buttonRecognize = findViewById(R.id.buttonRecognize);
        buttonRecognize.setOnClickListener(v -> openCamera());

        Button buttonAddNewDevice = findViewById(R.id.buttonAddNew);
        buttonAddNewDevice.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddNewDeviceActivity.class);
            startActivity(intent);
        });

        // Camera permissions
        requestCameraPermission();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void showDeviceListDialog() {
        final List<Device> deviceList = new ArrayList<>();
        final List<Device> filteredList = new ArrayList<>();
        final DeviceAdapter[] adapter = new DeviceAdapter[1];

        AppDatabase db = Room.databaseBuilder(getApplicationContext(),
                AppDatabase.class, "devices.db").allowMainThreadQueries().build();

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_device_list, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerView);
        EditText searchEditText = dialogView.findViewById(R.id.searchEditText);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

// Dialog luodaan nyt vasta myöhemmin
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setTitle("Select a Device")
                .setNegativeButton("Cancel", null)
                .create();

// Luo adapteri ja aseta se myöhemmin
        adapter[0] = new DeviceAdapter(filteredList, new DeviceAdapter.OnDeviceClickListener() {
            @Override
            public void onDeviceClick(Device device) {
                Toast.makeText(MainActivity.this, "Selected: " + device.getMake(), Toast.LENGTH_SHORT).show();
                dialog.dismiss();

                Intent intent = new Intent(MainActivity.this, MenuActivity.class);
                intent.putExtra("device", device);
                startActivity(intent);
                finish();
            }

            @Override
            public void onDeviceLongClick(Device device) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage("Delete this device?")
                        .setPositiveButton("Yes", (dialog, which) -> {
                            new Thread(() -> {
                                db.deviceDao().delete(device);
                                deviceList.remove(device);
                                filteredList.remove(device);
                                runOnUiThread(adapter[0]::notifyDataSetChanged);
                            }).start();
                        })
                        .setNegativeButton("No", null)
                        .show();
            }
        });

        recyclerView.setAdapter(adapter[0]);

// Haetaan tietokannan laitteet taustasäikeessä
        new Thread(() -> {
            deviceList.addAll(db.deviceDao().getAllDevices());
            filteredList.addAll(deviceList);
            runOnUiThread(adapter[0]::notifyDataSetChanged);
        }).start();

// Hakukenttä
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filteredList.clear();
                for (Device device : deviceList) {
                    if (device.getMake().toLowerCase().contains(s.toString().toLowerCase()) ||
                            device.getModel().toLowerCase().contains(s.toString().toLowerCase())) {
                        filteredList.add(device);
                    }
                }
                adapter[0].notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });

        if (!isFinishing() && !isDestroyed()) {
            dialog.show();
        }


    }

        private void openCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(cameraIntent);
        } else {
            resultTextView.setText("No camera permission granted");
        }
    }

    private void requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, 100);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            if (grantResults.length == 0 || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                resultTextView.setText("No camera permission granted");
            }
        }
    }

    private ByteBuffer loadModelFile() throws IOException {
        FileInputStream inputStream = new FileInputStream(getAssets().openFd("model.tflite").getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = getAssets().openFd("model.tflite").getStartOffset();
        long declaredLength = getAssets().openFd("model.tflite").getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    public void classifyImage(Bitmap bitmap) {
        if (labels == null || labels.isEmpty()) {
            resultTextView.setText("Labels.txt not found");
            return;
        }

        ByteBuffer byteBuffer = convertBitmapToByteBuffer(bitmap);
        float[][] output = new float[1][labels.size()];
        tflite.run(byteBuffer, output);

        int predictedIndex = getMaxIndex(output[0]);
        String predictedLabel = labels.get(predictedIndex);
        float confidence = output[0][predictedIndex];

        if (confidence < 0.5) {
            showRetryDialog();
            resultTextView.setText("Not recognized (confidence < 50%)");
        } else {
            showConfirmationDialog(predictedLabel, confidence);
        }
    }

    private void showConfirmationDialog(String deviceName, float confidence) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        builder.setMessage("Recognized device: " + deviceName +
                "\nConfidence: " + String.format("%.1f", confidence * 100) + "%" +
                "\nIs this correct?");

        builder.setPositiveButton("YES", (dialog, which) -> {
            Toast.makeText(this, "Device accepted", Toast.LENGTH_SHORT).show();
            showMenu(deviceName);
        });

        builder.setNeutralButton("Try again", (dialog, which) -> openCamera());

        builder.show();
    }

    private void showRetryDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Not recognized");
        builder.setMessage("Device not recognized (confidence < 50%). Try again?");
        builder.setPositiveButton("Try again", (dialog, which) -> openCamera());
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showMenu(String deviceName) {
        Intent intent = new Intent(MainActivity.this, MenuActivity.class);
        intent.putExtra(MenuActivity.EXTRA_DEVICE_NAME, deviceName);
        startActivity(intent);
    }

    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        int size = 224;
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * size * size * 3);
        byteBuffer.order(ByteOrder.nativeOrder());
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, size, size, true);

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                int pixel = scaledBitmap.getPixel(j, i);
                byteBuffer.putFloat(((pixel >> 16) & 0xFF) / 255.0f); // R
                byteBuffer.putFloat(((pixel >> 8) & 0xFF) / 255.0f);  // G
                byteBuffer.putFloat((pixel & 0xFF) / 255.0f);         // B
            }
        }

        return byteBuffer;
    }

    private int getMaxIndex(float[] output) {
        int index = 0;
        float max = output[0];
        for (int i = 1; i < output.length; i++) {
            if (output[i] > max) {
                max = output[i];
                index = i;
            }
        }
        return index;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tflite != null) {
            tflite.close();
        }
    }
}
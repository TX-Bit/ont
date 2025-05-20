package com.example.ont;

import com.example.ont.database.AppDatabase;
import com.example.ont.database.Device;
import com.example.ont.database.DeviceAdapter;
import com.example.ont.database.DeviceDao;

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

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

import com.example.ont.addnewdevice.AddNewDeviceActivity;
import com.example.ont.database.Device;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;
public class MainActivity extends AppCompatActivity {

    private Interpreter tflite;
    private List<String> labels;
    private TextView resultTextView;
    FirebaseFirestore db = FirebaseFirestore.getInstance();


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
                // Ei tehdä mitään – swipe back estetty
            }
        });


        try {
            tflite = new Interpreter(loadModelFile());
            labels = LabelReader.loadLabels(getAssets().open("labels.txt"));
        } catch (IOException e) {
            Log.e("MainActivity", "Error loading model", e);
        }

        // Nappien kuuntelijat

        Button buttonSelectFromList = findViewById(R.id.buttonSelectFromList);
        buttonSelectFromList.setOnClickListener(v -> showDeviceListDialog());

        Button buttonRecognize = findViewById(R.id.buttonRecognize);
        buttonRecognize.setOnClickListener(v -> openCamera());

        Button buttonAddNewDevice = findViewById(R.id.buttonAddNew);
        buttonAddNewDevice.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddNewDeviceActivity.class);
            startActivity(intent);

        });

        // Kameran luvat
        requestCameraPermission();

    }

    @SuppressLint("NotifyDataSetChanged")
    private void showDeviceListDialog() {
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_device_list, null);

        // Initialize RecyclerView and EditText
        RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerView);
        EditText searchEditText = dialogView.findViewById(R.id.searchEditText);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        List<Device> deviceList = new ArrayList<>();
        List<Device> filteredList = new ArrayList<>();
        DeviceAdapter adapter = new DeviceAdapter(filteredList);
        recyclerView.setAdapter(adapter);

        // Fetch devices from Firestore
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("devices")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    deviceList.addAll(queryDocumentSnapshots.toObjects(Device.class));
                    filteredList.addAll(deviceList); // Populate filteredList immediately
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to fetch devices", Toast.LENGTH_SHORT).show();
                });

        // Filter devices based on search input
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No action needed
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
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                // No action needed
            }
        });

        // Create and show the dialog
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setTitle("Select a Device")
                .setNegativeButton("Cancel", null)
                .create();
        dialog.show();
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

    // Avaa ponnahdusikkunan, jossa kysytään käyttäjältä, onko laite oikea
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

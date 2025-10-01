package com.example.ont;

import com.example.ont.database.Device;
import com.example.ont.database.DeviceAdapter;
import com.example.ont.addnewdevice.AddNewDeviceActivity;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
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

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private Interpreter tflite;
    private List<String> labels;
    private TextView resultTextView;
    private FirebaseFirestore db;
    private DeviceAdapter deviceAdapter; // DeviceAdapter luokan jäsenmuuttujana

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    if (extras != null) {
                        Bitmap imageBitmap = (Bitmap) extras.get("data");
                        if (imageBitmap != null) {
                            classifyImage(imageBitmap);
                        } else {
                            Log.e(TAG, "ImageBitmap is null from camera result.");
                            Toast.makeText(this, "Failed to capture image.", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        resultTextView = findViewById(R.id.resultTextView);
        db = FirebaseFirestore.getInstance();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Do nothing – swipe back disabled
            }
        });

        // Load LiteRT model
        try {
            ByteBuffer modelBuffer = loadModelFile();
            tflite = new Interpreter(modelBuffer);
            labels = LabelReader.loadLabels(getAssets().open("labels.txt"));
        } catch (IOException e) {
            Log.e(TAG, "Error loading model or labels", e);
            resultTextView.setText(getString(R.string.error_loading_model));
            Toast.makeText(this, getString(R.string.error_loading_model), Toast.LENGTH_LONG).show();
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

        requestCameraPermission();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void showDeviceListDialog() {
        final List<Device> deviceListFromFirebase = new ArrayList<>();
        final List<Device> filteredList = new ArrayList<>();

        // Alusta luokan jäsenmuuttuja deviceAdapter
        deviceAdapter = new DeviceAdapter(filteredList, new DeviceAdapter.OnDeviceClickListener() {
            @Override
            public void onDeviceClick(Device device) {
                Intent intent = new Intent(MainActivity.this, MenuActivity.class);
                intent.putExtra("device", device);
                startActivity(intent);
                // Tässä voisi myös sulkea dialogin, jos dialog-muuttuja on saatavilla
                // esim. tekemällä dialog-muuttujasta final ja siirtämällä sen alustus ennen adapterin alustusta
            }

            @Override
            public void onDeviceLongClick(Device device) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(getString(R.string.delete_device_confirmation, device.getMake() + " " + device.getModel()))
                        .setPositiveButton(getString(R.string.yes), (d, which) -> {
                            if (device.getDocumentId() != null && !device.getDocumentId().isEmpty()) {
                                db.collection("devices").document(device.getDocumentId())
                                        .delete()
                                        .addOnSuccessListener(aVoid -> {
                                            Toast.makeText(MainActivity.this, getString(R.string.device_deleted_success), Toast.LENGTH_SHORT).show();
                                            deviceListFromFirebase.remove(device);
                                            filteredList.remove(device);
                                            if (deviceAdapter != null) {
                                                deviceAdapter.notifyDataSetChanged();
                                            }
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.w(TAG, "Error deleting document", e);
                                            Toast.makeText(MainActivity.this, getString(R.string.error_deleting_device, e.getMessage()), Toast.LENGTH_SHORT).show();
                                        });
                            } else {
                                Log.w(TAG, "Attempted to delete device with null or empty document ID.");
                                Toast.makeText(MainActivity.this, getString(R.string.error_device_id_missing), Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton(getString(R.string.no), null)
                        .show();
            }
        });

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_device_list, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerView);
        EditText searchEditText = dialogView.findViewById(R.id.searchEditText);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(deviceAdapter); // Käytä luokan jäsenmuuttujaa

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setTitle(getString(R.string.select_a_device_title))
                .setNegativeButton(getString(R.string.cancel), (d, which) -> d.dismiss())
                .create();

        db.collection("devices")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        deviceListFromFirebase.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Device device = document.toObject(Device.class);
                            deviceListFromFirebase.add(device);
                        }
                        filteredList.clear();
                        filteredList.addAll(deviceListFromFirebase);
                        if (deviceAdapter != null) {
                            deviceAdapter.notifyDataSetChanged();
                        }
                        Log.d(TAG, "Fetched " + deviceListFromFirebase.size() + " devices from Firebase.");
                        if (deviceListFromFirebase.isEmpty()) {
                            Toast.makeText(MainActivity.this, getString(R.string.no_devices_found_in_db), Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.w(TAG, "Error getting documents.", task.getException());
                        Toast.makeText(MainActivity.this, getString(R.string.error_loading_devices, task.getException() != null ? task.getException().getMessage() : "Unknown error"), Toast.LENGTH_SHORT).show();
                    }
                });

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filteredList.clear();
                String searchText = s.toString().toLowerCase(Locale.getDefault());
                if (searchText.isEmpty()) {
                    filteredList.addAll(deviceListFromFirebase);
                } else {
                    for (Device device : deviceListFromFirebase) {
                        String make = device.getMake() != null ? device.getMake().toLowerCase(Locale.getDefault()) : "";
                        String model = device.getModel() != null ? device.getModel().toLowerCase(Locale.getDefault()) : "";
                        String type = device.getType() != null ? device.getType().toLowerCase(Locale.getDefault()) : "";
                        if (make.contains(searchText) || model.contains(searchText) || type.contains(searchText)) {
                            filteredList.add(device);
                        }
                    }
                }
                if (deviceAdapter != null) {
                    deviceAdapter.notifyDataSetChanged();
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        if (!isFinishing() && !isDestroyed()) {
            dialog.show();
        }
    }

    private void openCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
           // if (cameraIntent.resolveActivity(getPackageManager()) != null) {
                cameraLauncher.launch(cameraIntent);
           // } else {
           //     Toast.makeText(this, getString(R.string.no_camera_app_found), Toast.LENGTH_SHORT).show();
           // }
        } else {
            resultTextView.setText(getString(R.string.no_camera_permission_granted));
        }
    }

    private void requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 100);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, getString(R.string.camera_permission_granted), Toast.LENGTH_SHORT).show();
            } else {
                resultTextView.setText(getString(R.string.no_camera_permission_granted));
                Toast.makeText(this, getString(R.string.camera_permission_denied), Toast.LENGTH_LONG).show();
            }
        }
    }

    private ByteBuffer loadModelFile() throws IOException {
        // Oikea tapa ladata tiedosto assets-kansiosta TensorFlow Litea varten
        AssetFileDescriptor fileDescriptor = getAssets().openFd("model.tflite");
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        ByteBuffer buffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);

        // Sulje streamit ja kuvaaja
        fileChannel.close();
        inputStream.close();
        fileDescriptor.close();

        return buffer;
    }

    // Jos sinun tarvitsee lukea jokin muu tekstitiedosto assets-kansiosta (kuten labels.txt),
    // LabelReader.java todennäköisesti hoitaa sen jo oikein.
    // Mutta jos sinulla olisi tarve lukea yleinen tekstitiedosto assets-kansiosta, tässä esimerkki:
    private String readAssetTextFile(String fileName) throws IOException {
        StringBuilder stringBuilder = new StringBuilder();
        InputStream inputStream = null;
        BufferedReader reader = null;
        try {
            inputStream = getAssets().open(fileName); // Käytä AssetManageria tiedoston avaamiseen
            reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;
            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line).append('\n');
            }
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing asset file streams", e);
            }
        }
        // Poista viimeinen rivinvaihto, jos se ei ole toivottavaa
        if (stringBuilder.length() > 0 && stringBuilder.charAt(stringBuilder.length() - 1) == '\n') {
            stringBuilder.setLength(stringBuilder.length() - 1);
        }
        return stringBuilder.toString();
    }
    public void classifyImage(Bitmap bitmap) {
        if (tflite == null) {
            Log.e(TAG, "TFLite model is not initialized.");
            resultTextView.setText(getString(R.string.error_model_not_initialized));
            return;
        }
        if (labels == null || labels.isEmpty()) {
            Log.e(TAG, "Labels are not loaded.");
            resultTextView.setText(getString(R.string.labels_not_found));
            return;
        }

        ByteBuffer byteBuffer = convertBitmapToByteBuffer(bitmap);
        float[][] output = new float[1][labels.size()];

        try {
            tflite.run(byteBuffer, output);
        } catch (Exception e) {
            Log.e(TAG, "Error running TFLite model", e);
            resultTextView.setText(getString(R.string.error_classification));
            Toast.makeText(this, getString(R.string.error_classification), Toast.LENGTH_SHORT).show();
            return;
        }

        int predictedIndex = getMaxIndex(output[0]);
        if (predictedIndex == -1 || predictedIndex >= labels.size()) {
            Log.e(TAG, "Invalid predicted index: " + predictedIndex);
            resultTextView.setText(getString(R.string.error_invalid_prediction));
            return;
        }

        String predictedLabel = labels.get(predictedIndex);
        float confidence = output[0][predictedIndex];

        String resultString = getString(R.string.recognition_result_format,
                predictedLabel,
                String.format(Locale.US, "%.1f", confidence * 100));
        resultTextView.setText(resultString);

        if (confidence < 0.5) {
            showRetryDialog(resultString);
        } else {
            showConfirmationDialog(predictedLabel, confidence, resultString);
        }
    }

    private void showConfirmationDialog(String deviceName, float confidence, String resultString) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.device_recognized_title))
                .setMessage(getString(R.string.recognized_device_confirmation_dialog, resultString))
                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                    Toast.makeText(this, getString(R.string.device_accepted_toast, deviceName), Toast.LENGTH_SHORT).show();
                    showMenuForDevice(deviceName);
                })
                .setNeutralButton(getString(R.string.try_again), (dialog, which) -> openCamera())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void showRetryDialog(String resultString) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.not_recognized_title_dialog))
                .setMessage(getString(R.string.not_recognized_message_retry_dialog, resultString))
                .setPositiveButton(getString(R.string.try_again), (dialog, which) -> openCamera())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void showMenuForDevice(String recognizedDeviceName) {
        db.collection("devices")
                .whereEqualTo("type", recognizedDeviceName)
                .limit(1)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        Device selectedDevice = task.getResult().getDocuments().get(0).toObject(Device.class);
                        if (selectedDevice != null) {
                            Intent intent = new Intent(MainActivity.this, MenuActivity.class);
                            intent.putExtra("device", selectedDevice);
                            startActivity(intent);
                        } else {
                            Log.w(TAG, "Fetched device is null after conversion for: " + recognizedDeviceName);
                            Toast.makeText(MainActivity.this, getString(R.string.device_details_not_found_toast, recognizedDeviceName), Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.w(TAG, "Error finding device in Firebase or device not found for: " + recognizedDeviceName, task.getException());
                        Toast.makeText(MainActivity.this, getString(R.string.device_not_found_in_db_toast, recognizedDeviceName), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        int inputSize = 224;
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3);
        byteBuffer.order(ByteOrder.nativeOrder());
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true);
        int[] intValues = new int[inputSize * inputSize];
        scaledBitmap.getPixels(intValues, 0, scaledBitmap.getWidth(), 0, 0, scaledBitmap.getWidth(), scaledBitmap.getHeight());
        int pixel = 0;
        for (int i = 0; i < inputSize; ++i) {
            for (int j = 0; j < inputSize; ++j) {
                final int val = intValues[pixel++];
                byteBuffer.putFloat(((val >> 16) & 0xFF) / 255.0f); // R
                byteBuffer.putFloat(((val >> 8) & 0xFF) / 255.0f);  // G
                byteBuffer.putFloat((val & 0xFF) / 255.0f);         // B
            }
        }
        return byteBuffer;
    }

    private int getMaxIndex(float[] output) {
        if (output == null || output.length == 0) {
            Log.e(TAG, "Output array for getMaxIndex is null or empty.");
            return -1;
        }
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
            tflite = null;
        }
    }
}

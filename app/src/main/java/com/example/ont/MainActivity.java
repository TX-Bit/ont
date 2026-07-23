package com.example.ont;

import com.example.ont.database.Device;
import com.example.ont.database.DeviceAdapter;
import com.example.ont.addnewdevice.AddNewDeviceActivity;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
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

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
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
    private DeviceAdapter deviceAdapter;

    // Alusta kamera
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

    private String currentLanguage = "EN";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Kirjautuminen ja asetukset vielä tekemättä


        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        topAppBar.setNavigationOnClickListener(v -> Toast.makeText(this, "User profile clicked", Toast.LENGTH_SHORT).show());

        topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show();
                return true;
            } else if (item.getItemId() == R.id.action_language) {
                toggleLanguage(item);
                return true;
            }
            return false;
        });

        db = FirebaseFirestore.getInstance();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Sivun takaisinpainaminen estetty
            }
        });

        // Asynkroninen mallin lataus Firebase:sta
        loadModelFileFromFirebase(new OnModelLoaded() {
            @Override
            public void onLoaded(ByteBuffer modelBuffer) {
                runOnUiThread(() -> {
                    try {
                        tflite = new Interpreter(modelBuffer);

                        loadLabelsFileFromFirebase(new OnLabelsLoaded() {
                            @Override
                            public void onLoaded(List<String> loadedLabels) {
                                labels = loadedLabels;
                                Log.d(TAG, "Model and labels loaded successfully. labels count: " + (labels != null ? labels.size() : 0));
                            }

                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Error loading labels from Firebase", e);
                                resultTextView.setText(getString(R.string.error_loading_model));
                                Toast.makeText(MainActivity.this, getString(R.string.error_loading_model), Toast.LENGTH_LONG).show();
                            }
                        });
                    } catch (Exception e) {
                        Log.e(TAG, "Error initializing interpreter", e);
                        resultTextView.setText(getString(R.string.error_loading_model));
                        Toast.makeText(MainActivity.this, getString(R.string.error_loading_model), Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Failed to load model from Firebase", e);
                runOnUiThread(() -> {
                    resultTextView.setText(getString(R.string.error_loading_model));
                    Toast.makeText(MainActivity.this, getString(R.string.error_loading_model), Toast.LENGTH_LONG).show();
                });
            }
        });

        resultTextView = findViewById(R.id.resultText);


        // Valitse laite listasta -nappi

        Button buttonSelectFromList = findViewById(R.id.buttonSelectFromList);
        buttonSelectFromList.setOnClickListener(v -> showDeviceListDialog());

        // Tunnista laite kameralla -nappi

        Button buttonRecognize = findViewById(R.id.buttonRecognize);
        buttonRecognize.setOnClickListener(v -> openCamera());

        // Lisää uusi laite -nappi

        Button buttonAddNewDevice = findViewById(R.id.buttonAddNew);
        buttonAddNewDevice.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddNewDeviceActivity.class);
            startActivity(intent);
        });

        requestCameraPermission();
    }

    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        MenuItem langItem = menu.findItem(R.id.action_language);
        View langLayout = langItem.getActionView();
        if (langLayout != null) {
            TextView langText = langLayout.findViewById(R.id.text_language_code);
            langText.setText(currentLanguage);
        }
        return super.onPrepareOptionsMenu(menu);
    }


    private void toggleLanguage(MenuItem item) {
        if (currentLanguage.equals("EN")) {
            currentLanguage = "FI";
            Toast.makeText(this, "Kieli vaihdettu suomeksi", Toast.LENGTH_SHORT).show();
        } else {
            currentLanguage = "EN";
            Toast.makeText(this, "Language switched to English", Toast.LENGTH_SHORT).show();
        }
        invalidateOptionsMenu();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void showDeviceListDialog() {
        final List<Device> deviceListFromFirebase = new ArrayList<>();
        final List<Device> filteredList = new ArrayList<>();


        deviceAdapter = new DeviceAdapter(filteredList, new DeviceAdapter.OnDeviceClickListener() {
            @Override
            public void onDeviceClick(Device device) {
                Intent intent = new Intent(MainActivity.this, MenuActivity.class);
                intent.putExtra("device", device);
                startActivity(intent);
            }

            // Laitetta pitkään painettaessa kysytään poistetaanko laite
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
        recyclerView.setAdapter(deviceAdapter);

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

            // Suodattaa laitelistaa kirjoitetun tekstin perusteella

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
            @Override public void afterTextChanged(Editable s) {}
        });

        if (!isFinishing() && !isDestroyed()) {
            dialog.show();
        }
    }

    private void openCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(cameraIntent);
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
                Toast.makeText(this, getString(R.string.camera_permission_denied), Toast.LENGTH_LONG).show();
            }
        }
    }

    private interface OnModelLoaded {
        void onLoaded(ByteBuffer modelBuffer);
        void onError(Exception e);
    }

    private interface OnLabelsLoaded {
        void onLoaded(List<String> labels);
        void onError(Exception e);
    }

    // Lataa `files/model.tflite` Firebase Storage:sta ja palauttaa ByteBufferin callbackin kautta.
    private void loadModelFileFromFirebase(OnModelLoaded callback) {
        try {
            String gsUrl = "gs://oppari-1e7a8.firebasestorage.app";
            StorageReference storageRef = FirebaseStorage.getInstance().getReferenceFromUrl(gsUrl)
                    .child("files/model.tflite");

            File localFile = new File(getCacheDir(), "model.tflite");
            storageRef.getFile(localFile)
                    .addOnSuccessListener(taskSnapshot -> {
                        try (FileInputStream fis = new FileInputStream(localFile);
                             FileChannel fileChannel = fis.getChannel()) {

                            ByteBuffer buffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, 0, fileChannel.size());
                            buffer.order(ByteOrder.nativeOrder());
                            callback.onLoaded(buffer);
                        } catch (IOException e) {
                            callback.onError(e);
                        }
                    })
                    .addOnFailureListener(callback::onError);
        } catch (Exception e) {
            callback.onError(e);
        }
    }

    private void loadLabelsFileFromFirebase(OnLabelsLoaded callback) {
        try {
            String gsUrl = "gs://oppari-1e7a8.firebasestorage.app/files";
            StorageReference storageRef = FirebaseStorage.getInstance().getReferenceFromUrl(gsUrl)
                    .child("labels.txt");

            File localFile = new File(getCacheDir(), "labels.txt");
            storageRef.getFile(localFile)
                    .addOnSuccessListener(taskSnapshot -> {
                        try (InputStream is = new FileInputStream(localFile)) {
                            List<String> loaded = null;
                            try {
                                loaded = LabelReader.loadLabels(is); // Yritä ladata käyttäen LabelReader-luokkaa
                            } catch (Exception ignored) {
                            }
                            if (loaded == null) {
                                loaded = new ArrayList<>();
                                try (BufferedReader br = new BufferedReader(new FileReader(localFile))) {
                                    String line;
                                    while ((line = br.readLine()) != null) {
                                        if (!line.trim().isEmpty()) loaded.add(line.trim());
                                    }
                                }
                            }
                            callback.onLoaded(loaded);
                        } catch (IOException e) {
                            callback.onError(e);
                        }
                    })
                    .addOnFailureListener(callback::onError);
        } catch (Exception e) {
            callback.onError(e);
        }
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

// predictedLabel on tässä vaiheessa imageId-numero (esim. "2")
        fetchDeviceTypeFromFirebase(predictedLabel, confidence, bitmap);
    }

    // Avaa pop-up dialogin, jossa käyttäjältä kysytään vahvistusta tunnistetusta laitteesta

    private void showConfirmationDialog(String deviceName, float confidence, String resultString, Bitmap deviceBitmap) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_device_confirmation, null);
        ImageView deviceImageView = dialogView.findViewById(R.id.deviceImageView);
        TextView deviceTextView = dialogView.findViewById(R.id.deviceTextView);

        deviceImageView.setImageBitmap(deviceBitmap);
        deviceTextView.setText(resultString);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.device_recognized_title))
                .setView(dialogView)
                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                    Toast.makeText(this, getString(R.string.device_accepted_toast, deviceName), Toast.LENGTH_SHORT).show();
                    showMenuForDevice(deviceName);
                })
                .setNeutralButton(getString(R.string.no), (dialog, which) -> showRetryDialog(resultString))
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }


    // Yritä uudelleen tunnistusta
    private void showRetryDialog(String resultString) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.not_recognized_title_dialog))
                .setMessage(getString(R.string.not_recognized_message_retry_dialog, resultString))
                .setPositiveButton(getString(R.string.try_again), (dialog, which) -> openCamera())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    // Näyttää laitteen valikon tunnistetun laitteen nimen perusteella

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
                            Log.d(TAG, "Fetched device is null after conversion for: " + recognizedDeviceName);
                            Toast.makeText(MainActivity.this, getString(R.string.device_details_not_found_toast, recognizedDeviceName), Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.d(TAG, "Error finding device in Firebase or device not found for: " + recognizedDeviceName, task.getException());
                        Toast.makeText(MainActivity.this, getString(R.string.device_not_found_in_db_toast, recognizedDeviceName), Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Muuntaa Bitmap-kuvan ByteBuffer-muotoon TFLite-mallia varten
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

    // Hakee suurimman arvon indeksin taulukosta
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


     // Hakee laitteen tyypin Firestore-tietokannasta imageId:n perusteella.
     // Kun tyyppi löytyy, se korvaa predictedLabelin ja näyttää sen TextView:ssä.

    @SuppressLint("SetTextI18n")
    private void fetchDeviceTypeFromFirebase(String imageId, float confidence) {
        db.collection("devices")
                .whereEqualTo("imageId", imageId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        // Haetaan device-dokumentti
                        QueryDocumentSnapshot document = querySnapshot.getDocuments().get(0);
                        String deviceType = document.getString("type");
                        String imageName = document.getString("imageId"); // esim. "2"

                        if (deviceType != null && !deviceType.isEmpty() && imageName != null) {
                            // Lataa kuva Firebase Storage:sta
                            StorageReference imageRef = FirebaseStorage.getInstance()
                                    .getReference().child("images/" + imageName + ".jpg");

                            final long ONE_MEGABYTE = 1024 * 1024;
                            imageRef.getBytes(ONE_MEGABYTE).addOnSuccessListener(bytes -> {
                                Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);

                                String resultString = getString(R.string.recognition_result_format,
                                        deviceType,
                                        String.format(Locale.US, "%.1f", confidence * 100));

                                resultTextView.setText(resultString);

                                // Näytä dialogi kuvalla
                                showConfirmationDialog(deviceType, confidence, resultString, bitmap);

                            }).addOnFailureListener(e -> {
                                Log.e(TAG, "Error loading image from Firebase Storage", e);
                                Toast.makeText(this, "Failed to load device image", Toast.LENGTH_SHORT).show();

                                // Näytä dialogi ilman kuvaa
                                String resultString = getString(R.string.recognition_result_format,
                                        deviceType,
                                        String.format(Locale.US, "%.1f", confidence * 100));
                                showConfirmationDialog(deviceType, confidence, resultString, null);
                            });

                        } else {
                            resultTextView.setText(getString(R.string.device_type_not_found));
                            Toast.makeText(this, "Device type or imageId not found", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        resultTextView.setText(getString(R.string.device_not_found_in_db_toast, imageId));
                        Toast.makeText(this, "Device not found " + imageId, Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firestore fetch failed: " + e.getMessage(), e);
                    resultTextView.setText("Error fetching device type");
                });
    }



    // Sulje TFLite-tulkki aktiviteetin tuhoutuessa

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tflite != null) {
            tflite.close();
            tflite = null;
        }
    }
}

package com.example.ont;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.MediaStoreOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.PermissionChecker;

import com.google.common.util.concurrent.ListenableFuture;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddNewDeviceActivity extends AppCompatActivity {

    private static final String TAG = "AddNewDeviceActivity";
    private static final int REQUEST_CODE_PERMISSIONS = 100;
    private static final String[] REQUIRED_PERMISSIONS =
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P ?
                    new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO, Manifest.permission.WRITE_EXTERNAL_STORAGE} :
                    new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO};

    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private VideoCapture<Recorder> videoCapture;
    private Recording recording;
    private ExecutorService cameraExecutor;

    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_addnewdevice);

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Rekisteröi oikeuksien käsittelyyn tarkoitettu launcher
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                permissions -> {
                    boolean allPermissionsGranted = true;
                    for (Boolean granted : permissions.values()) {
                        if (!granted) {
                            allPermissionsGranted = false;
                            break;
                        }
                    }
                    if (allPermissionsGranted) {
                        startCamera();
                    } else {
                        Toast.makeText(this, "Kamera- ja tallennusoikeudet hylättiin", Toast.LENGTH_SHORT).show();
                        // Siirry takaisin, jos oikeuksia ei myönnetä
                        Intent intent = new Intent(AddNewDeviceActivity.this, MenuActivity.class);
                        startActivity(intent);
                        finish(); // Lopeta nykyinen aktiviteetti
                    }
                });

        Button buttonAddVideo = findViewById(R.id.buttonAddVideo);
        Button buttonBack = findViewById(R.id.buttonBack);

        // Tarkista ja pyydä oikeudet käynnistyksen yhteydessä
        if (allPermissionsGranted()) {
            startCamera();
        } else {
            requestPermissions();
        }

        buttonAddVideo.setOnClickListener(v -> captureVideo());

        buttonBack.setOnClickListener(v -> {
            Intent intent = new Intent(AddNewDeviceActivity.this, MenuActivity.class);
            startActivity(intent);
            finish(); // Lopeta nykyinen aktiviteetti
        });
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void requestPermissions() {
        permissionLauncher.launch(REQUIRED_PERMISSIONS);
    }

    private void startCamera() {
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindPreview(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error starting CameraX", e);
                Toast.makeText(this, "Kameran käynnistys epäonnistui", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(AddNewDeviceActivity.this, MenuActivity.class);
                startActivity(intent);
                finish(); // Lopeta nykyinen aktiviteetti
            }
        }, ContextCompat.getMainExecutor(this));
    }

    void bindPreview(@NonNull ProcessCameraProvider cameraProvider) {
        // Preview use case (jos haluat näyttää esikatselun)
        // Layoutissasi täytyy olla PreviewView
        // Preview preview = new Preview.Builder().build();
        // PreviewView viewFinder = findViewById(R.id.viewFinder); // Oletetaan, että sinulla on PreviewView layoutissa
        // preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

        // Video capture use case
        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HIGHEST)) // Or another appropriate QualitySelector
                .build();

        videoCapture = VideoCapture.withOutput(recorder);

        // Select back camera as a default
        CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

        try {
            // Unbind use cases before rebinding
            cameraProvider.unbindAll();

            // Bind use cases to camera
            cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    // preview, // Include if you have a PreviewView
                    videoCapture);

        } catch (Exception exc) {
            Log.e(TAG, "Use case binding failed", exc);
        }
    }

    private void captureVideo() {
        if (videoCapture == null) return;

        String name = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US)
                .format(System.currentTimeMillis());

        ContentValues contentValues = new ContentValues();
        contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");

        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
            contentValues.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/CameraX-Video");
        }

        MediaStoreOutputOptions outputOptions = new MediaStoreOutputOptions
                .Builder(getContentResolver(), MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                .setContentValues(contentValues)
                .build();

        // 🔴 Tämä on oleellinen muutos: saat Recorderin suoraan
        Recorder recorder = (Recorder) videoCapture.getOutput();

        if (recording != null) {
            recording.stop();
            recording = null;
        } else {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                // TODO: Consider calling
                //    ActivityCompat#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for ActivityCompat#requestPermissions for more details.
                return;
            }
            recording = recorder
                    .prepareRecording(this, outputOptions)
                    .withAudioEnabled()
                    .start(ContextCompat.getMainExecutor(this), videoRecordEvent -> {

                        if (videoRecordEvent instanceof VideoRecordEvent.Start) {
                            Log.i(TAG, "Recording started");

                        } else if (videoRecordEvent instanceof VideoRecordEvent.Finalize) {
                            VideoRecordEvent.Finalize finalizeEvent = (VideoRecordEvent.Finalize) videoRecordEvent;

                            if (!finalizeEvent.hasError()) {
                                Uri savedUri = finalizeEvent.getOutputResults().getOutputUri();
                                Toast.makeText(this, "Tallennettu: " + savedUri, Toast.LENGTH_SHORT).show();

                                Intent intent = new Intent(this, MenuActivity.class);
                                startActivity(intent);
                                finish();

                            } else {
                                Log.e(TAG, "Video capture failed: " + finalizeEvent.getError());
                                Toast.makeText(this, "Tallennus epäonnistui", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
        }
    }


}



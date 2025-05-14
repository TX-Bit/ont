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
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.MediaStoreOutputOptions;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.content.PermissionChecker;

import com.google.common.util.concurrent.ListenableFuture;

import org.checkerframework.checker.units.qual.A;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddNewDeviceActivity extends AppCompatActivity {

    private static final String TAG = "AddNewDeviceActivity";
    private static final String[] REQUIRED_PERMISSIONS =
            new String[]{Manifest.permission.CAMERA};

    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ExecutorService cameraExecutor;

    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_addnewdevice);

        cameraExecutor = Executors.newSingleThreadExecutor();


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
                        Toast.makeText(this, "Permissions rejected", Toast.LENGTH_SHORT).show();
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

        buttonAddVideo.setOnClickListener(v -> {
            Intent intent = new Intent(AddNewDeviceActivity.this, VideoCaptureActivity.class);
            startActivity(intent);
        });

        buttonBack.setOnClickListener(v -> {
            //Intent intent = new Intent(AddNewDeviceActivity.this, MainActivity.class);
            // startActivity(intent);
            startActivity(new Intent(this, FirebaseImageViewerActivity.class));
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
                Toast.makeText(this, "Start of the camera failed", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(AddNewDeviceActivity.this, MenuActivity.class);
                startActivity(intent);
                finish(); // Lopeta nykyinen aktiviteetti
            }
        }, ContextCompat.getMainExecutor(this));
    }

    void bindPreview(@NonNull ProcessCameraProvider cameraProvider) {
        CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

        try {
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector);
        } catch (Exception exc) {
            Log.e(TAG, "Use case binding failed", exc);
        }
    }


}

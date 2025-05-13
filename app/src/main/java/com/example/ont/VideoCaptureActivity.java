package com.example.ont;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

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
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VideoCaptureActivity extends AppCompatActivity {

    private PreviewView viewFinder;
    private VideoCapture<Recorder> videoCapture;
    private Recording recording;
    private ExecutorService cameraExecutor;
    private Button buttonStartRecording;
    private Handler handler = new Handler();
    private Runnable stopRunnable;
    private static final int MAX_DURATION = 20000; // 20 sekuntia

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_capture);

        viewFinder = findViewById(R.id.viewFinder);
        buttonStartRecording = findViewById(R.id.buttonStartRecording);
        cameraExecutor = Executors.newSingleThreadExecutor();

        if (!hasPermissions()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 10);
        } else {
            startCamera();
        }

        buttonStartRecording.setOnClickListener(v -> {
            if (recording != null) {
                stopRecording();
            } else {
                startRecording();
            }
        });
    }

    private boolean hasPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                Recorder recorder = new Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                        .build();

                videoCapture = VideoCapture.withOutput(recorder);

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, videoCapture);

            } catch (ExecutionException | InterruptedException e) {
                Log.e("VideoCaptureActivity", "Camera init failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void startRecording() {
        if (videoCapture == null || recording != null) return;

        String name = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US)
                .format(System.currentTimeMillis());

        ContentValues contentValues = new ContentValues();
        contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");

        Uri videoUri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues);
        if (videoUri == null) {
            Log.e("VideoCaptureActivity", "Failed to create URI");
            return;
        }

        MediaStoreOutputOptions outputOptions = new MediaStoreOutputOptions.Builder(getContentResolver(), videoUri)
                .setContentValues(contentValues)
                .build();

        Recorder recorder = videoCapture.getOutput();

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
        recording = recorder.prepareRecording(this, outputOptions)
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(this), event -> {
                    if (event instanceof androidx.camera.video.VideoRecordEvent.Finalize) {
                        Uri savedUri = ((androidx.camera.video.VideoRecordEvent.Finalize) event).getOutputResults().getOutputUri();
                        Log.d("VideoCaptureActivity", "Saved to: " + savedUri);

                        String path = getRealPathFromURI(savedUri);
                        if (path != null) {
                            try {
                                VideoToFrames.extractFrames(path);
                            } catch (IOException e) {
                                Log.e("VideoCaptureActivity", "Frame extraction error", e);
                            }
                        }

                        recording = null;
                        buttonStartRecording.setBackgroundResource(R.drawable.button_start_video);
                        Toast.makeText(this, "Video saved", Toast.LENGTH_SHORT).show();
                        finish(); // 🔁 Sulje näkymä
                    }
                });

        buttonStartRecording.setBackgroundResource(R.drawable.button_stop_video);
        Toast.makeText(this, "Tallennus käynnissä", Toast.LENGTH_SHORT).show();

        stopRunnable = this::stopRecording;
        handler.postDelayed(stopRunnable, MAX_DURATION);
    }

    private void stopRecording() {
        if (recording != null) {
            recording.stop();
            recording = null;
            handler.removeCallbacks(stopRunnable);
            buttonStartRecording.setBackgroundResource(R.drawable.button_start_video);
        }
    }

    private String getRealPathFromURI(Uri contentUri) {
        String[] proj = {MediaStore.Video.Media.DATA};
        try (Cursor cursor = getContentResolver().query(contentUri, proj, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA);
                return cursor.getString(columnIndex);
            }
        }
        return null;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (hasPermissions()) {
            startCamera();
        } else {
            Toast.makeText(this, "Kamera- ja äänioikeudet tarvitaan", Toast.LENGTH_LONG).show();
        }
    }
}

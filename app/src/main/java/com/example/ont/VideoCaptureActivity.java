package com.example.ont;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.core.processing.SurfaceProcessorNode;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.PendingRecording;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.ont.addnewdevice.FirebaseImageViewerActivity;
import com.example.ont.addnewdevice.VideoCropActivity;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.io.File;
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

    private RelativeLayout loadingLayout;
    private ProgressBar progressBar;
    private TextView textView;

    private Handler handler = new Handler();
    private static final int MAX_DURATION = 20000; // Videon pituus max. 20 sekuntia

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == RESULT_OK) {
            String croppedVideoPath = data.getStringExtra("croppedVideoPath");
            if (croppedVideoPath != null) {
                uploadToFirebase(new File(croppedVideoPath));
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_capture);

        viewFinder = findViewById(R.id.viewFinder);
        buttonStartRecording = findViewById(R.id.buttonStartRecording);

        loadingLayout = findViewById(R.id.loadingOverlay);
        progressBar = findViewById(R.id.progressBar);
        textView = findViewById(R.id.textView);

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
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                Recorder recorder = new Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HD))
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

        String fileName = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(System.currentTimeMillis()) + ".mp4";
        File outputDir = getExternalFilesDir(null);
        File videoFile = new File(outputDir, fileName);

        FileOutputOptions outputOptions = new FileOutputOptions.Builder(videoFile).build();
        Recorder recorder = videoCapture.getOutput();

        PendingRecording pendingRecording = recorder.prepareRecording(this, outputOptions);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pendingRecording = pendingRecording.withAudioEnabled();
        }

        // Sisällä startRecording()-metodin pendingRecording.start()-kutsun callbackissa:
        recording = pendingRecording.start(ContextCompat.getMainExecutor(this), event -> {
            if (event instanceof VideoRecordEvent.Finalize) {
                VideoRecordEvent.Finalize finalizeEvent = (VideoRecordEvent.Finalize) event;
                if (!finalizeEvent.hasError()) {
                    Uri savedUri = finalizeEvent.getOutputResults().getOutputUri();
                    Log.d("VideoCaptureActivity", "Video saved to: " + savedUri.getPath());

                    // Olettaen, että videoFile on edelleen saatavilla tässä skoopissa
                    // (se on startRecording()-metodin paikallinen muuttuja, joten sen pitäisi olla)
                    if (videoFile != null && videoFile.exists()) {
                        // KUTSU UPLOADTOFIREBASE TÄSSÄ!
                        uploadToFirebase(videoFile);
                    } else {
                        Log.e("VideoCaptureActivity", "Video file is null or does not exist after recording.");
                        Toast.makeText(this, "Error accessing recorded video file.", Toast.LENGTH_SHORT).show();
                        // Harkitse, mitä tässä tilanteessa tehdään, ehkä paluu MainActivityyn.
                        // Intent intent = new Intent(VideoCaptureActivity.this, MainActivity.class);
                        // startActivity(intent);
                        // finish();
                    }
                } else {
                    recording.close(); // Sulje tallennus virhetilanteessa
                    recording = null;
                    Log.e("VideoCaptureActivity", "Video recording failed with error: " + finalizeEvent.getError());
                    Toast.makeText(this, "Video recording failed: " + getErrorMessage(finalizeEvent.getError()), Toast.LENGTH_LONG).show();
                }

                // POISTA TAI KOMMENTOI NÄMÄ, JOS HALUAT ETTÄ UPLOADTOFIREBASE HOITAA SIIRTYMISEN:
                // Intent intent = new Intent(VideoCaptureActivity.this, FirebaseImageViewerActivity.class);
                // startActivity(intent);
                // finish();
            }
        });


        buttonStartRecording.setBackgroundResource(R.drawable.button_stop_video);
        Toast.makeText(this, "Recording", Toast.LENGTH_SHORT).show();
        handler.postDelayed(this::stopRecording, MAX_DURATION);
    }

    private String getErrorMessage(int error) {
        return null;
    }

    private void stopRecording() {
        if (recording != null) {
            recording.stop();
            recording = null;
            handler.removeCallbacksAndMessages(null);
            buttonStartRecording.setBackgroundResource(R.drawable.button_start_video);
        }
    }



    private void uploadToFirebase(File videoFile) {
        buttonStartRecording.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
        textView.setVisibility(View.VISIBLE);
        textView.setText("Loading video...");
        loadingLayout.setVisibility(View.VISIBLE);

        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference storageRef = storage.getReference();
        StorageReference videoRef = storageRef.child("videos/" + videoFile.getName());

        UploadTask uploadTask = videoRef.putFile(Uri.fromFile(videoFile));

        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
            textView.setText("Uploading video to the cloud.. " + (int) progress + "%");
        });

        uploadTask.addOnSuccessListener(taskSnapshot -> {
            textView.setText("Creating images...");

            new Thread(() -> {
                try {
                    File[] frameFiles = VideoToFrames.extractFrames(this, videoFile.getAbsolutePath());
                    int totalFrames = frameFiles.length;
                    int[] uploaded = {0};

                    for (File frame : frameFiles) {
                        Uri fileUri = Uri.fromFile(frame);
                        StorageReference imageRef = storageRef.child("images/" + frame.getName());

                        imageRef.putFile(fileUri)
                                .addOnSuccessListener(task -> {
                                    uploaded[0]++;
                                    int percent = 100 + (int) ((double) uploaded[0] / totalFrames * 100);
                                    int displayPercent = (int) (percent / 2.0);

                                    runOnUiThread(() -> textView.setText("Uploading images to the cloud.. " + displayPercent + "%"));

                                    if (uploaded[0] == totalFrames) {
                                        runOnUiThread(() -> {
                                            Toast.makeText(this, "Video and images loaded", Toast.LENGTH_SHORT).show();
                                            progressBar.setVisibility(View.GONE);
                                            textView.setVisibility(View.GONE);
                                            loadingLayout.setVisibility(View.GONE);

                                            Intent intent = new Intent(VideoCaptureActivity.this, FirebaseImageViewerActivity.class);
                                            startActivity(intent);
                                            finish();
                                        });
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e("FirebaseUpload", "Image uploading failed", e);
                                    runOnUiThread(() -> Toast.makeText(this, "Image uploading failed", Toast.LENGTH_SHORT).show());
                                });
                    }

                } catch (Exception e) {
                    Log.e("Upload", "Error in images", e);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Error creating images", Toast.LENGTH_SHORT).show();
                        progressBar.setVisibility(View.GONE);
                        textView.setVisibility(View.GONE);
                        finish();
                    });
                }
            }).start();

        }).addOnFailureListener(e -> {
            progressBar.setVisibility(View.GONE);
            textView.setVisibility(View.GONE);
            Toast.makeText(this, "Loading video failed!", Toast.LENGTH_SHORT).show();
            Log.e("FirebaseUpload", "❌ Upload failed", e);
            finish();
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (hasPermissions()) {
            startCamera();
        } else {
            Toast.makeText(this, "Camera- and microphone permissions required", Toast.LENGTH_LONG).show();
        }
    }
}

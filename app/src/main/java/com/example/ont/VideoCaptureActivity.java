package com.example.ont;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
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

import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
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

    private RelativeLayout loadingLayout;
    private ProgressBar progressBar;
    private TextView textView;

    private Handler handler = new Handler();
    private static final int MAX_DURATION = 20000; // 20 sekuntia

    @SuppressLint("MissingInflatedId")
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

        String fileName = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(System.currentTimeMillis()) + ".mp4";
        File outputDir = getExternalFilesDir(null);
        File videoFile = new File(outputDir, fileName);

        FileOutputOptions outputOptions = new FileOutputOptions.Builder(videoFile).build();
        Recorder recorder = videoCapture.getOutput();

        PendingRecording pendingRecording = recorder.prepareRecording(this, outputOptions);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pendingRecording = pendingRecording.withAudioEnabled();
        }

        recording = pendingRecording.start(ContextCompat.getMainExecutor(this), event -> {
            if (event instanceof VideoRecordEvent.Finalize) {
                Uri savedUri = ((VideoRecordEvent.Finalize) event).getOutputResults().getOutputUri();
                Log.d("VideoCaptureActivity", "Video saved to: " + savedUri);

                uploadToFirebase(videoFile);

                recording = null;
                buttonStartRecording.setBackgroundResource(R.drawable.button_start_video);
                Toast.makeText(this, "Video tallennettu", Toast.LENGTH_SHORT).show();
            }
        });

        buttonStartRecording.setBackgroundResource(R.drawable.button_stop_video);
        Toast.makeText(this, "Tallennus käynnissä", Toast.LENGTH_SHORT).show();
        handler.postDelayed(this::stopRecording, MAX_DURATION);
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
        progressBar.setVisibility(View.VISIBLE);
        textView.setVisibility(View.VISIBLE);
        textView.setText("Ladataan videota...");

        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference storageRef = storage.getReference();
        StorageReference videoRef = storageRef.child("videos/" + videoFile.getName());

        UploadTask uploadTask = videoRef.putFile(Uri.fromFile(videoFile));

        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
            textView.setText("Ladataan videota... " + (int) progress + "%");
        });

        uploadTask.addOnSuccessListener(taskSnapshot -> {
            textView.setText("Luodaan kuvia...");

            new Thread(() -> {
                try {
                    File[] frameFiles = VideoToFrames.extractFrames(videoFile.getAbsolutePath()); // Tee tämä palauttamaan File[]

                    int total = frameFiles.length;
                    int uploaded = 0;

                    for (File frame : frameFiles) {
                        Uri fileUri = Uri.fromFile(frame);
                        StorageReference imageRef = storageRef.child("images/" + frame.getName());
                        UploadTask imgTask = imageRef.putFile(fileUri);

                        // Synchronous wait
                        while (!imgTask.isComplete()) {
                            // optional: small sleep
                        }

                        uploaded++;

                        int totalProgress = 100 + (int) ((double) uploaded / total * 100); // Esim. 100% video + 100% kuvat
                        int percent = (int) ((totalProgress / 2.0)); // Yhdistetty 0–100%
                        runOnUiThread(() -> textView.setText("Ladataan kuvia... " + percent + "%"));
                    }

                    runOnUiThread(() -> {
                        Toast.makeText(this, "Video ja kuvat ladattu!", Toast.LENGTH_SHORT).show();
                        progressBar.setVisibility(View.GONE);
                        textView.setVisibility(View.GONE);
                        finish(); // sulje kamera ja palaa edelliseen
                    });

                } catch (Exception e) {
                    Log.e("Upload", "Virhe kehyksissä", e);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Kehysten käsittely epäonnistui!", Toast.LENGTH_SHORT).show();
                        progressBar.setVisibility(View.GONE);
                        textView.setVisibility(View.GONE);
                        finish();
                    });
                }
            }).start();

        }).addOnFailureListener(e -> {
            progressBar.setVisibility(View.GONE);
            textView.setVisibility(View.GONE);
            Toast.makeText(this, "Videon lataus epäonnistui!", Toast.LENGTH_SHORT).show();
            Log.e("FirebaseUpload", "❌ Upload failed", e);
            finish();
        });
    }


    private void extractFramesAndUpload(String videoPath) throws IOException {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        retriever.setDataSource(videoPath);

        String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
        long durationMs = Long.parseLong(durationStr);
        long frameIntervalMs = 1000; // 1 kuva / sekunti

        int totalFrames = (int) (durationMs / frameIntervalMs);
        int uploadedFrames = 0;

        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference imagesRef = storage.getReference().child("images");

        for (long t = 0; t < durationMs; t += frameIntervalMs) {
            Bitmap frame = retriever.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST);
            if (frame != null) {
                String fileName = "frame_" + t + ".jpg";

                try {
                    File tempFile = File.createTempFile("frame_", ".jpg", getCacheDir());
                    FileOutputStream out = new FileOutputStream(tempFile);
                    frame.compress(Bitmap.CompressFormat.JPEG, 90, out);
                    out.close();

                    Uri frameUri = Uri.fromFile(tempFile);
                    StorageReference frameRef = imagesRef.child(fileName);

                    UploadTask frameUpload = frameRef.putFile(frameUri);
                    while (!frameUpload.isComplete()) {
                        Thread.sleep(50);
                    }

                    uploadedFrames++;
                    int progressPercent = (int) (100.0 * uploadedFrames / totalFrames);
                    int finalProgress = progressPercent;
                    runOnUiThread(() -> textView.setText("Luodaan kuvia: " + finalProgress + "%"));

                } catch (IOException | InterruptedException e) {
                    Log.e("FrameUpload", "Virhe: " + e.getMessage());
                }
            }
        }

        retriever.release();
        runOnUiThread(() -> {
            textView.setText("Kuvat ladattu!");
            progressBar.setVisibility(View.GONE);
        });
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

package com.example.ont.addnewdevice;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ont.MainActivity;
import com.example.ont.R;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;

public class FirebaseImageViewerActivity extends AppCompatActivity implements FirebaseImageAdapter.OnImageClickListener {

    private ProgressBar progressBar;
    private FirebaseImageAdapter adapter;
    private final List<String> imageUrls = new ArrayList<>();
    Button nextButton, cancelButton;
    private long lastClickTime = 0;
    private static final long DOUBLE_CLICK_TIME_DELTA = 300;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_firebase_imageviewer);

        String folderName = getIntent().getStringExtra("folderName");

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        nextButton = findViewById(R.id.nextButton);
        cancelButton = findViewById(R.id.cancelButton);

        adapter = new FirebaseImageAdapter(imageUrls, this);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        recyclerView.setAdapter(adapter);

        loadImagesFromFirebase(folderName);

        cancelButton.setOnClickListener(v -> showConfirmationDialog());
    }

    @SuppressLint("NotifyDataSetChanged")
    private void loadImagesFromFirebase(String folderName) {
        progressBar.setVisibility(View.VISIBLE); // Latauksen statusruutu näkyviin
        FirebaseStorage storage = FirebaseStorage.getInstance();
        String fullFolderName = "images/" + folderName;
        StorageReference imagesRef = storage.getReference().child(fullFolderName);

        imagesRef.listAll().addOnSuccessListener(listResult -> {
            for (StorageReference item : listResult.getItems()) {
                item.getDownloadUrl().addOnSuccessListener(uri -> {
                    imageUrls.add(uri.toString());
                    adapter.notifyDataSetChanged();
                });
            }
            progressBar.setVisibility(View.GONE);
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Error loading images", Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
        });
    }

    @Override
    public void onImageClick(String imageUrl, int position) {
        long clickTime = SystemClock.elapsedRealtime();

        // Tuplaklikkauksella avautuu fullscreen-näkymä

        if (clickTime - lastClickTime < DOUBLE_CLICK_TIME_DELTA) {
            Intent intent = new Intent(FirebaseImageViewerActivity.this, FullscreenImageActivity.class);
            intent.putExtra("imageUrl", imageUrl);
            startActivity(intent);
        } else {
            lastClickTime = clickTime;
        }

        adapter.setSelectedPosition(position);

        nextButton = findViewById(R.id.nextButton);
        nextButton.setVisibility(View.VISIBLE);

        String folderName = getIntent().getStringExtra("folderName");
        nextButton.setOnClickListener(v -> {
            Intent intent = new Intent(FirebaseImageViewerActivity.this, AskInfo.class);
            intent.putExtra("imageUrl", imageUrl);
            if (folderName != null) {
                intent.putExtra("folderName", folderName);
            }
            startActivity(intent);
        });
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("Cancel the process and return to main menu?");
        builder.setPositiveButton("YES", (dialog, which) -> {
            Intent intent = new Intent(FirebaseImageViewerActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("NO", (dialog, which) -> dialog.dismiss());
        builder.show();
    }
}

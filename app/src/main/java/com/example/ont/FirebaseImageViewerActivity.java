package com.example.ont;

import static android.app.ProgressDialog.show;

import static androidx.compose.ui.semantics.SemanticsPropertiesKt.dismiss;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.ListResult;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;

// Tämä luokka on tarkoitettu Firebasesta ladattavien kuvien näyttämiseen RecyclerView:ssä

public class FirebaseImageViewerActivity extends AppCompatActivity implements FirebaseImageAdapter.OnImageClickListener {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private FirebaseImageAdapter adapter;
    private final List<String> imageUrls = new ArrayList<>();
    Button nextButton, cancelButton;
    private int selectedPosition = RecyclerView.NO_POSITION;
    private long lastClickTime = 0;
    private static final long DOUBLE_CLICK_TIME_DELTA = 300;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_firebase_imageviewer);

        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        nextButton = findViewById(R.id.nextButton);
        cancelButton = findViewById(R.id.cancelButton);

        adapter = new FirebaseImageAdapter(imageUrls, this);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        recyclerView.setAdapter(adapter);

        loadImagesFromFirebase();

        cancelButton.setOnClickListener(v -> showConfirmationDialog());
    }

    private void loadImagesFromFirebase() {
        progressBar.setVisibility(View.VISIBLE);
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference imagesRef = storage.getReference().child("images");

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

        if (clickTime - lastClickTime < DOUBLE_CLICK_TIME_DELTA) {

            // Kaksoisklikkaus havaittu, avaa kuva koko näytössä

            Intent intent = new Intent(FirebaseImageViewerActivity.this, FullscreenImageActivity.class);
            intent.putExtra("imageUrl", imageUrl);
            startActivity(intent);
        } else {
            lastClickTime = clickTime;
        }

            // Aseta uusi valinta
            selectedPosition = position;
            adapter.setSelectedPosition(position);
            nextButton = findViewById(R.id.nextButton);
            nextButton.setVisibility(View.VISIBLE);

            nextButton.setOnClickListener(v -> {
                Intent intent = new Intent(FirebaseImageViewerActivity.this, AskInfo.class);
                intent.putExtra("imageUrl", imageUrl);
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
        builder.setNegativeButton("NO", (dialog, which) -> {
            dialog.dismiss();
        });
        builder.show();
    }
}

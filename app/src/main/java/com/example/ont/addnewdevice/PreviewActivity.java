package com.example.ont.addnewdevice;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import com.example.ont.MainActivity;
import com.example.ont.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.auth.FirebaseAuth;
import com.bumptech.glide.Glide;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class PreviewActivity extends AppCompatActivity {

    private static final String TAG = "PreviewActivity";

    private String type, make, model, imagePath, manualLink, notesLink;
    private FirebaseAuth auth;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preview);

        auth = FirebaseAuth.getInstance();

        TextView textType = findViewById(R.id.textType);
        TextView textMake = findViewById(R.id.textMake);
        TextView textModel = findViewById(R.id.textModel);
        TextView textNotes = findViewById(R.id.textNotes);
        ImageView imageView = findViewById(R.id.imageView);

        Button acceptButton = findViewById(R.id.acceptButton);
        Button cancelButton = findViewById(R.id.cancelButton);

        Intent intent = getIntent();
        type = intent.getStringExtra("type");
        make = intent.getStringExtra("make");
        model = intent.getStringExtra("model");
        imagePath = intent.getStringExtra("imagePath");
        manualLink = intent.getStringExtra("manualLink");
        notesLink = intent.getStringExtra("notesLink");
        // read imageId as string (may be folderName passed from previous activity)
        String imageIdExtra = intent.getStringExtra("imageId");

        textType.setText("Type: " + (type == null ? "" : type));
        textMake.setText("Make: " + (make == null ? "" : make));
        textModel.setText("Model: " + (model == null ? "" : model));
        if (notesLink != null && !notesLink.isEmpty()) {
            textNotes.setText("Notes: " + notesLink);
            textNotes.setVisibility(View.VISIBLE);
        } else {
            textNotes.setVisibility(View.GONE);
        }

        Glide.with(this)
                .load(imagePath)
                .into(imageView);

        acceptButton.setOnClickListener(v -> {
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            if (imagePath != null && (imagePath.startsWith("content://") || imagePath.startsWith("file://"))) {
                // upload local file; prefer imageIdExtra if provided
                if (auth.getCurrentUser() == null) {
                    auth.signInAnonymously()
                            .addOnSuccessListener(authResult -> uploadAfterAuth(db, imageIdExtra))
                            .addOnFailureListener(e -> Toast.makeText(this, "Auth failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                } else {
                    uploadAfterAuth(db, imageIdExtra);
                }
            } else if (imagePath != null && imagePath.startsWith("https://")) {
                // remote image: if imageIdExtra provided, use it; otherwise compute next numeric id from devices collection
                if (imageIdExtra != null && !imageIdExtra.isEmpty()) {
                    saveDeviceToFirestore(db, type, make, model, imagePath, manualLink, notesLink, imageIdExtra);
                } else {
                    getNextNumericImageIdThenSave(db, type, make, model, imagePath, manualLink, notesLink);
                }
            } else {
                Toast.makeText(this, "Invalid image path", Toast.LENGTH_LONG).show();
            }
        });


        cancelButton.setOnClickListener(v -> showConfirmationDialog());
    }

    private void uploadAfterAuth(FirebaseFirestore db, String preferredImageId) {
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference imagesRoot = storage.getReference().child("images");
        final Uri imageUri = Uri.parse(imagePath);

        if (preferredImageId != null && !preferredImageId.isEmpty()) {
            // use provided folder name
            uploadToFolderAndSave(imagesRoot, preferredImageId, imageUri, db);
            return;
        }

        // determine next numeric folder id by listing prefixes under images/
        imagesRoot.listAll()
                .addOnSuccessListener(listResult -> {
                    int max = 0;
                    for (StorageReference prefix : listResult.getPrefixes()) {
                        String name = prefix.getName();
                        try {
                            int n = Integer.parseInt(name);
                            if (n > max) max = n;
                        } catch (NumberFormatException ignored) {
                            // ignore non-numeric folder names
                        }
                    }
                    final int nextId = max + 1;
                    Log.d(TAG, "Calculated next image folder id: " + nextId);
                    uploadToFolderAndSave(imagesRoot, String.valueOf(nextId), imageUri, db);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to list images folders, falling back to id=1", e);
                    uploadToFolderAndSave(imagesRoot, "1", imageUri, db);
                });
    }

    private void uploadToFolderAndSave(StorageReference imagesRoot, String folderName, Uri imageUri, FirebaseFirestore db) {
        StorageReference newImageRef = imagesRoot.child(folderName).child("kuva.jpg");

        newImageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> taskSnapshot.getStorage().getDownloadUrl()
                        .addOnSuccessListener(downloadUri -> {
                            Log.d(TAG, "Upload successful, downloadUrl: " + downloadUri + " imageId: " + folderName);
                            saveDeviceToFirestore(db, type, make, model, downloadUri.toString(), manualLink, notesLink, folderName);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Upload succeeded but failed to get download URL", e);
                            Toast.makeText(this, "Upload succeeded but cannot get download URL: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            saveDeviceToFirestore(db, type, make, model, null, manualLink, notesLink, folderName);
                        }))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error uploading image", e);
                    Toast.makeText(this, "Error uploading image: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void getNextNumericImageIdThenSave(FirebaseFirestore db, String type, String make, String model,
                                               String picture, String manual, String notes) {
        db.collection("devices")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    long max = 0;
                    for (com.google.firebase.firestore.DocumentSnapshot ds : querySnapshot.getDocuments()) {
                        Object v = ds.get("imageId");
                        if (v instanceof Number) {
                            long n = ((Number) v).longValue();
                            if (n > max) max = n;
                        } else if (v instanceof String) {
                            try {
                                long n = Long.parseLong((String) v);
                                if (n > max) max = n;
                            } catch (NumberFormatException ignored) {
                                // non-numeric imageId, ignore
                            }
                        }
                    }
                    long nextId = max + 1;
                    saveDeviceToFirestore(db, type, make, model, picture, manual, notes, String.valueOf(nextId));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to read devices collection to compute next id", e);
                    // fallback: save without numeric id
                    saveDeviceToFirestore(db, type, make, model, picture, manual, notes, null);
                });
    }

    private void saveDeviceToFirestore(FirebaseFirestore db, String type, String make, String model,
                                       String picture, String manual, String notes, String imageId) {
        java.util.Map<String, Object> deviceMap = new java.util.HashMap<>();
        deviceMap.put("type", type);
        deviceMap.put("make", make);
        deviceMap.put("model", model);
        deviceMap.put("picture", picture);
        deviceMap.put("manual", manual);
        deviceMap.put("notes", notes);
        deviceMap.put("imageId", imageId);

        Log.d(TAG, "Saving device to Firestore with map: " + deviceMap);
        db.collection("devices")
                .add(deviceMap)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "Device saved. Document ID: " + documentReference.getId());
                    Toast.makeText(this, "Device saved to Firebase", Toast.LENGTH_SHORT).show();
                    Intent mainIntent = new Intent(PreviewActivity.this, MainActivity.class);
                    startActivity(mainIntent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error saving device: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e(TAG, "Error saving device", e);
                });
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("Cancel the process and return to main menu?");
        builder.setPositiveButton("YES", (dialog, which) -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("NO", (dialog, which) -> dialog.dismiss());
        builder.show();
    }
}

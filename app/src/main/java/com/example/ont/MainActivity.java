package com.example.ont;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private Interpreter tflite;
    private List<String> labels;
    private TextView resultTextView;

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    Bitmap imageBitmap = (Bitmap) extras.get("data");
                    classifyImage(imageBitmap);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        resultTextView = findViewById(R.id.resultTextView);

        Button buttonRecognize = findViewById(R.id.buttonRecognize);
        buttonRecognize.setOnClickListener(v -> openCamera());

        requestCameraPermission();

        try {
            tflite = new Interpreter(loadModelFile());
            labels = LabelReader.loadLabels(getAssets().open("labels.txt"));
        } catch (IOException e) {
            Log.e("MainActivity", "Virhe mallin lataamisessa", e);
        }
    }

    private void openCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(cameraIntent);
        } else {
            resultTextView.setText("Kameraoikeutta ei ole myönnetty.");
        }
    }

    private void requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, 100);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            if (grantResults.length == 0 || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                resultTextView.setText("Kameraoikeus hylättiin.");
            }
        }
    }

    private ByteBuffer loadModelFile() throws IOException {
        FileInputStream inputStream = new FileInputStream(getAssets().openFd("model.tflite").getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = getAssets().openFd("model.tflite").getStartOffset();
        long declaredLength = getAssets().openFd("model.tflite").getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    public void classifyImage(Bitmap bitmap) {
        if (labels == null || labels.isEmpty()) {
            resultTextView.setText("Luokitusvirhe: labels.txt puuttuu tai on tyhjä");
            return;
        }

        ByteBuffer byteBuffer = convertBitmapToByteBuffer(bitmap);
        float[][] output = new float[1][labels.size()];
        tflite.run(byteBuffer, output);

        int predictedIndex = getMaxIndex(output[0]);
        String predictedLabel = labels.get(predictedIndex);
        float confidence = output[0][predictedIndex];

        resultTextView.setText("Tunnistettu: " + predictedLabel + "\nVarmuus: " + confidence * 100 + "%");
    }

    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        int size = 224;
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * size * size * 3);
        byteBuffer.order(ByteOrder.nativeOrder());
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, size, size, true);

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                int pixel = scaledBitmap.getPixel(j, i);
                byteBuffer.putFloat(((pixel >> 16) & 0xFF) / 255.0f); // R
                byteBuffer.putFloat(((pixel >> 8) & 0xFF) / 255.0f);  // G
                byteBuffer.putFloat((pixel & 0xFF) / 255.0f);         // B
            }
        }

        return byteBuffer;
    }

    private int getMaxIndex(float[] output) {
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
        }
    }
}

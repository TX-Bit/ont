package com.example.ont;

import static com.example.ont.MainActivity.Devices.devices;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;


public class MainActivity extends AppCompatActivity {

    Button picture;
    int imageSize = 224;
    private Interpreter tflite;

    public static class Devices {
        public static final String[][] devices = {
                {"Transmitter", "HART", "6337A", "_337a"},
                {"Switch", "Schmearsal", "Z4V7H 335-11Z-M20","switchi"},
                {"Rasia", "LIDL", "Malli3","rasia"}
                };
    }
    private ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() == RESULT_OK) {
            Intent data = result.getData();
            if (data != null) {
                Bundle extras = data.getExtras();
                Bitmap image = (Bitmap) extras.get("data");
                if (image != null) {
                    classifyImage(image);
                }
            }
        }
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        try {
            tflite = new Interpreter(loadModelFile());
            Log.d("MyApp", "Malli ladattu onnistuneesti.");
        } catch (Exception e) {
            Log.e("MyApp", "Mallin lataus epäonnistui.", e);
        }

        picture = findViewById(R.id.buttonRecognize);

        picture.setOnClickListener(view -> {
            openCamera();
        });
    }

    public void openCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
        } else {
            Intent takePicture = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            activityResultLauncher.launch(takePicture);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Bundle extras = data.getExtras();
            Bitmap image = (Bitmap) extras.get("data");
            if (image != null) {
                showImageAlertDialog(image);

                // Haetaan tunnistettu laitetyyppi

                String detectedDeviceType = getIntent().getStringExtra("deviceType");
                if (detectedDeviceType != null) {
                    // Etsitään laitetyypin indeksi taulukosta
                    int deviceIndex = -1;
                    for (int i = 0; i < Devices.devices.length; i++) {
                        if (Devices.devices[i][0].equalsIgnoreCase(detectedDeviceType)) {
                            deviceIndex = i;
                            break;
                        }
                    }
                    if (deviceIndex != -1) {
                        // Laitetyyppi löytyi, asetetaan tekstikenttiin vastaavat tiedot
                        TextView titleTextView = findViewById(R.id.title);
                        titleTextView.setText(Devices.devices[deviceIndex][1]); // Laitteen merkki
                        TextView titleTextView2 = findViewById(R.id.title2);
                        titleTextView2.setText(Devices.devices[deviceIndex][2]); // Laitteen malli
                        TextView titleTextView3 = findViewById(R.id.title3);
                        titleTextView3.setText(detectedDeviceType); // Laitteen tyyppi
                    }
                }
            }
        }
    }


    private void showImageAlertDialog(Bitmap image) {
        ImageViewDialogFragment dialogFragment = new ImageViewDialogFragment();
        dialogFragment.setImage(image);
        dialogFragment.show(getSupportFragmentManager(), "ImageViewDialogFragment");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tflite != null) {
            tflite.close();
            Log.d("MyApp", "Interpreter suljettu.");
        }
    }

    private ByteBuffer loadModelFile() throws IOException {
        AssetFileDescriptor fileDescriptor = this.getAssets().openFd("3laitetta_tm1.tflite");
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        ByteBuffer buffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
        Log.d("MyApp", "Malli ladattu tiedostosta.");
        return buffer;
    }

    private void classifyImage(Bitmap image) {
        if (tflite != null) {
            ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * imageSize * imageSize * 3);
            byteBuffer.order(ByteOrder.nativeOrder());

            int[] intValues = new int[imageSize * imageSize];
            image.getPixels(intValues, 0, image.getWidth(), 0, 0, image.getWidth(), image.getHeight());
            int pixel = 0;
            for (int i = 0; i < imageSize; ++i) {
                for (int j = 0; j < imageSize; ++j) {
                    final int val = intValues[pixel++];
                    byteBuffer.putFloat((((val >> 16) & 0xFF) - 127.5f) / 127.5f);
                    byteBuffer.putFloat((((val >> 8) & 0xFF) - 127.5f) / 127.5f);
                    byteBuffer.putFloat(((val & 0xFF) - 127.5f) / 127.5f);
                }
            }

            float[][] outputVal = new float[1][3];
            try {
                tflite.run(byteBuffer, outputVal);

                float transmitterConfidence = outputVal[0][0];
                float switchConfidence = outputVal[0][1];
                float hammerConfidence = outputVal[0][2];

                // Aseta oletusarvo "Ei tunnistettu"
                String className = "Ei tunnistettu";
                float confidence = 0;

                // Tarkista, onko jokin luokka ylittänyt varmuuskynnyksen
                if (transmitterConfidence > 0.5 || switchConfidence > 0.5 || hammerConfidence > 0.5) {
                    // Määritä luokka, joka saavutti suurimman varmuuden
                    if (transmitterConfidence >= switchConfidence && transmitterConfidence >= hammerConfidence) {
                        className = Devices.devices[0][0]; // Haetaan ensimmäisen laitteen tyyppi
                        confidence = transmitterConfidence * 100;
                    } else if (switchConfidence >= transmitterConfidence && switchConfidence >= hammerConfidence) {
                        className = Devices.devices[1][0]; // Haetaan toisen laitteen tyyppi
                        confidence = switchConfidence * 100;
                    } else {
                        className = Devices.devices[2][0]; // Haetaan kolmannen laitteen tyyppi
                        confidence = hammerConfidence * 100;
                    }
                }

                // Lähetä tulos ja varmuus fragmentille
                String result = className;
                String confidenceString = String.format("Varmuus: %.2f%%", confidence);
                ImageViewDialogFragment dialogFragment = (ImageViewDialogFragment) getSupportFragmentManager().findFragmentByTag("ImageViewDialogFragment");
                if (dialogFragment != null) {
                    dialogFragment.setResult(result, confidenceString);
                }
            } catch (Exception e) {
                Log.e("MyApp", "Virhe mallin suorituksessa.", e);
            }
        }
    }


}


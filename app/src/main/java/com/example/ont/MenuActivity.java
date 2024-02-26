package com.example.ont;

import android.annotation.SuppressLint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        // Lue taulukko ja hae otsikon mukainen malli

        String[][] devices = MainActivity.Devices.devices;
        String lookfor = getIntent().getStringExtra("deviceType");
        String model = getModel(devices, lookfor);
        String brand = getBrand(devices, lookfor);



       // if (model != null) {

            TextView brandTextView = findViewById(R.id.title);
            brandTextView.setText(brand);

            TextView titleTextView = findViewById(R.id.title2);
            titleTextView.setText(lookfor);

            TextView modelTextView = findViewById(R.id.title3);
            modelTextView.setText(model);

            @SuppressLint("CutPasteId") ImageView imageView2 = findViewById(R.id.imageView);
            String imageName = getPicture(devices, lookfor);

        imageView2.setImageResource(getResources().getIdentifier(imageName, "drawable", getPackageName()));
        }
    //}

    private String getModel(String[][] devices, String title) {
        for (String[] device : devices) {
            if (device[0].equalsIgnoreCase(title)) {
                return device[2];
            }
        }
        return null;
    }
    private String getBrand(String[][] devices, String title) {
        for (String[] device : devices) {
            if (device[0].equalsIgnoreCase(title)) {
                return device[1];
            }
        }
        return null;
    }
    private String  getPicture(String[][] devices, String title) {
        for (String[] device : devices) {
            if (device[0].equalsIgnoreCase(title)) {
                // Hae kuvaresurssin nimi
                String pictureName = device[3];
                // Hae resurssin tunniste sen nimen perusteella
                Log.d("PictureName", pictureName);

                return pictureName;
            }
        }
        return null;
    }


}

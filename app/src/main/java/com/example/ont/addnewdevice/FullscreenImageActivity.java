package com.example.ont.addnewdevice;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.ont.R;
import java.io.File;

// Tämä luokka on tarkoitettu koko näytön kuvien näyttämiseen

public class FullscreenImageActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_fullscreen_image);
        ImageView imageView = findViewById(R.id.fullscreenImageView);

        // Hae kuva polku intentistä
        String imagePath = getIntent().getStringExtra("imagePath");
        if (imagePath != null) {
            // Lataa kuva Glide-kirjastolla
            Glide.with(this)
                    .load(Uri.fromFile(new File(imagePath)))
                    .into(imageView);
        } else {
            Toast.makeText(this, "No image provided", Toast.LENGTH_SHORT).show();
        }
        // Aseta koko näytön tila



    }
}
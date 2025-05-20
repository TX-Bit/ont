package com.example.ont;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

// Videon toistamiseen tarkoitettu aktiviteetti Satronin käyttöönotto-ohjeessa

public class VideoPlayerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        VideoView videoView = findViewById(R.id.videoView);

        // Tarkista, onko Intentissä videon nimi
        if (getIntent().hasExtra("videoFileName")) {
            String videoFileName = getIntent().getStringExtra("videoFileName");

            // Luo Uri videon nimen perusteella
            Uri videoUri = Uri.parse("android.resource://" + getPackageName() + "/raw/" + videoFileName);
            videoView.setVideoURI(videoUri);
            videoView.start();
        }

        Button closeButton = findViewById(R.id.closeButton);
        closeButton.setOnClickListener(v -> {
            finish(); // Sulkee aktiviteetin
        });
    }
}

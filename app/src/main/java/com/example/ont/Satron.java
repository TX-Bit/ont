package com.example.ont;


// Tämä on Satron-painetunnistimen käyttöönoton opastukseen liittyvä luokka.


import android.content.Intent;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class Satron extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_satron);

        Button button1 = findViewById(R.id.buttonInstall);
        Button button2 = findViewById(R.id.buttonConsistency);
        Button button3 = findViewById(R.id.buttonPV);
        Button manualButton = findViewById(R.id.buttonManual);

        button1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Satron.this, PictureViewer.class);
                intent.putExtra("valittuLaiteNimi", "Satron VC");
                startActivity(intent);
            }
        });

        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Satron.this, PictureViewer.class);
                intent.putExtra("valittuLaiteNimi", "Consistency");
                startActivity(intent);
            }
        });

        button3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Satron.this, PictureViewer.class);
                intent.putExtra("valittuLaiteNimi", "Channel-2");
                startActivity(intent);
            }
        });

        manualButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Satron.this, PDFview.class);
                startActivity(intent);
            }
        });
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Palauta aina true estääksesi kosketustoiminnot
        return true;
    }
}

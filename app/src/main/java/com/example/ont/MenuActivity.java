package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

   Button buttonNotes;
   Button buttonManual;
   Button buttonCheckList;
   Button backButton;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        buttonNotes = findViewById(R.id.buttonNotes);
        buttonManual = findViewById(R.id.buttonManual);
        buttonCheckList = findViewById(R.id.buttonCheckList);

        buttonManual.setOnClickListener(v -> {
            Intent intent = new Intent(MenuActivity.this, ManualActivity.class);
            startActivity(intent);

        });
        buttonNotes.setOnClickListener(v -> {
            Intent intent = new Intent(MenuActivity.this, NotesActivity.class);
            startActivity(intent);
        });




    }
}

package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.barteksc.pdfviewer.PDFView;
import com.github.barteksc.pdfviewer.listener.OnPageChangeListener;
import com.github.barteksc.pdfviewer.util.FitPolicy;

public class PDFview extends AppCompatActivity {

    public static final String EXTRA_PDF_NAME = "pdf_file_name";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual);

        PDFView pdfView = findViewById(R.id.pdfView);

        Intent intent = getIntent();
        String assetName = intent.getStringExtra(EXTRA_PDF_NAME);

        if (assetName == null || assetName.isEmpty()) {
            Toast.makeText(this, "PDF-tiedoston nimeä ei annettu!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        pdfView.fromAsset(assetName)
                .defaultPage(0)
                .enableSwipe(true)
                .swipeHorizontal(false)
                .enableDoubletap(true)
                .pageFling(true)
                .onPageChange(new OnPageChangeListener() {
                    @Override
                    public void onPageChanged(int page, int pageCount) {
                        // Tarvittaessa reagoi sivun vaihtoon
                    }
                })
                .pageFitPolicy(FitPolicy.WIDTH)
                .load();
    }
}

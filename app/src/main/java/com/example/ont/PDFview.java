package com.example.ont;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.barteksc.pdfviewer.PDFView;
import com.github.barteksc.pdfviewer.listener.OnPageChangeListener;
import com.github.barteksc.pdfviewer.util.FitPolicy;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class PDFview extends AppCompatActivity {

    public static final String EXTRA_PDF_URL = "pdf_url";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual);

        PDFView pdfView = findViewById(R.id.pdfView);

        Intent intent = getIntent();
        String pdfUrl = intent.getStringExtra(EXTRA_PDF_URL);

        if (pdfUrl == null || pdfUrl.isEmpty()) {
            Toast.makeText(this, "PDF URL not provided!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        new DownloadPdfTask(pdfView).execute(pdfUrl);
    }

    private class DownloadPdfTask extends AsyncTask<String, Void, File> {
        private PDFView pdfView;

        DownloadPdfTask(PDFView pdfView) {
            this.pdfView = pdfView;
        }

        @Override
        protected File doInBackground(String... strings) {
            String fileUrl = strings[0];
            try {
                URL url = new URL(fileUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();
                InputStream input = connection.getInputStream();
                File file = File.createTempFile("temp_pdf", ".pdf", getCacheDir());
                FileOutputStream output = new FileOutputStream(file);
                byte[] buffer = new byte[1024];
                int len;
                while ((len = input.read(buffer)) > 0) {
                    output.write(buffer, 0, len);
                }
                output.close();
                input.close();
                return file;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        @Override
        protected void onPostExecute(File file) {
            if (file != null) {
                pdfView.fromFile(file)
                        .defaultPage(0)
                        .enableSwipe(true)
                        .swipeHorizontal(false)
                        .enableDoubletap(true)
                        .pageFling(true)
                        .onPageChange(new OnPageChangeListener() {
                            @Override
                            public void onPageChanged(int page, int pageCount) {
                                // Handle page change if needed
                            }
                        })
                        .pageFitPolicy(FitPolicy.WIDTH)
                        .load();
            } else {
                Toast.makeText(PDFview.this, "Failed to load PDF!", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }
}
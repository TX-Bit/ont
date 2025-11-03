package com.example.ont;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.github.barteksc.pdfviewer.PDFView;
import com.github.barteksc.pdfviewer.util.FitPolicy;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PDFview extends AppCompatActivity {

    private static final String TAG = "PDFview";
    public static final String EXTRA_PDF_URL = "pdf_url";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual);

        final PDFView pdfView = findViewById(R.id.pdfView);

        Intent intent = getIntent();
        String pdfUrl = intent.getStringExtra(EXTRA_PDF_URL);

        if (pdfUrl == null || pdfUrl.isEmpty()) {
            Toast.makeText(this, "PDF URL not provided!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        downloadPdfAsync(pdfUrl, pdfView);
    }

    private void downloadPdfAsync(String fileUrl, PDFView pdfView) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            File file;
            HttpURLConnection connection = null;
            try {
                URL url = new URL(fileUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.connect();

                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new Exception("Server returned HTTP " + connection.getResponseCode());
                }

                try (InputStream input = connection.getInputStream()) {
                    file = File.createTempFile("temp_pdf", ".pdf", getCacheDir());
                    try (FileOutputStream output = new FileOutputStream(file)) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = input.read(buffer)) != -1) {
                            output.write(buffer, 0, len);
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error downloading PDF from: " + fileUrl, e);
                file = null;
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            File finalFile = file;
            mainHandler.post(() -> {
                if (finalFile != null) {
                    pdfView.fromFile(finalFile)
                            .defaultPage(0)
                            .enableSwipe(true)
                            .swipeHorizontal(false)
                            .enableDoubletap(true)
                            .pageFling(true)
                            .onPageChange((page, pageCount) -> {
                                // Sivunvaihdon käsittelijä, jos tarvitaan
                            })
                            .pageFitPolicy(FitPolicy.WIDTH)
                            .load();
                } else {
                    Toast.makeText(PDFview.this, "Failed to load PDF!", Toast.LENGTH_LONG).show();
                    finish();
                }
            });

            executor.shutdown();
        });
    }
}

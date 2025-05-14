package com.example.ont;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class WebViewActivity extends AppCompatActivity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview);

        webView = findViewById(R.id.webView);

       // String pdfUrl = "https://drive.google.com/file/d/119gzGgyBnUoUBhgf1Da7_IFa3EeVODBg/view?usp=drive_link";
        String pdfUrl = "https://drive.google.com/file/d/11fAsHl3SRTM9raLomoc_eOdiEZ1kZHI_/view?usp=drive_link";
        webView.setWebViewClient(new WebViewClient());
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);

        webView.loadUrl("https://docs.google.com/gview?embedded=true&url=" + pdfUrl);
    }
}

package com.nabd.player;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView webView;

    private final class NabdBridge {
        @JavascriptInterface
        public void openMusicLibrary() {
            runOnUiThread(() -> startActivity(new Intent(MainActivity.this, MusicLibraryActivity.class)));
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF09090D);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        webView.addJavascriptInterface(new NabdBridge(), "NabdAndroid");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Native entry point: this button opens the real Android music library.
                String js = "(function(){if(document.getElementById('nabdNativeLibrary'))return;"
                        + "var b=document.createElement('button');b.id='nabdNativeLibrary';"
                        + "b.type='button';b.textContent='♫  مكتبتي الموسيقية';"
                        + "b.setAttribute('aria-label','فتح مكتبة الموسيقى');"
                        + "b.style.cssText=\"position:fixed;z-index:99999;bottom:18px;left:16px;padding:13px 18px;border:1px solid rgba(255,255,255,.2);border-radius:999px;background:linear-gradient(135deg,#ff7b1a,#e85600);color:white;font:700 15px sans-serif;box-shadow:0 8px 28px rgba(255,106,0,.4);\";"
                        + "b.onclick=function(){if(window.NabdAndroid)NabdAndroid.openMusicLibrary();};"
                        + "document.body.appendChild(b);})();";
                view.evaluateJavascript(js, null);
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.loadUrl("file:///android_asset/index.html");
        setContentView(webView);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}

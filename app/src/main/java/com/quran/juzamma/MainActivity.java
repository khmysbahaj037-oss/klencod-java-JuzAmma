package com.quran.juzamma;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

public class MainActivity extends Activity {
    private WebView web;
    private boolean locked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/juz-amma.html");
    }

    private class Bridge {
        @JavascriptInterface
        public void lock() {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (!locked) {
                        locked = true;
                        try { startLockTask(); } catch (Exception e) { }
                    }
                }
            });
        }

        @JavascriptInterface
        public void unlock() {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (locked) {
                        locked = false;
                        try { stopLockTask(); } catch (Exception e) { }
                    }
                }
            });
        }
    }

    @Override
    public void onBackPressed() {
        if (!locked) super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
package com.quran.juzamma;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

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
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return cached(request.getUrl().toString());
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/juz-amma.html");
    }

    private File fileFor(String url) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-1").digest(url.getBytes("UTF-8"));
        StringBuilder name = new StringBuilder();
        for (byte b : hash) name.append(String.format(java.util.Locale.US, "%02x", b & 0xff));
        return new File(getFilesDir(), name.toString());
    }

    private WebResourceResponse cached(String url) {
        if (!url.startsWith("https://")) return null;
        try {
            File file = fileFor(url);
            if (!file.exists()) download(url, file);
            Map<String, String> headers = new HashMap<String, String>();
            headers.put("Access-Control-Allow-Origin", "*");
            String type = url.endsWith(".mp3") ? "audio/mpeg" : "application/json";
            return new WebResourceResponse(type, null, 200, "OK", headers, new FileInputStream(file));
        } catch (Exception e) {
            return null;
        }
    }

    private void download(String url, File file) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(30000);
        File tmp = File.createTempFile("part", null, getFilesDir());
        try {
            if (c.getResponseCode() != 200) throw new Exception("http");
            long expected = c.getContentLength();
            InputStream in = c.getInputStream();
            OutputStream out = new FileOutputStream(tmp);
            try {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            } finally {
                out.close();
                in.close();
            }
            if (expected >= 0 && tmp.length() != expected) throw new Exception("short");
            if (!tmp.renameTo(file)) throw new Exception("rename");
        } finally {
            tmp.delete();
            c.disconnect();
        }
    }

    private class Bridge {
        @JavascriptInterface
        public boolean has(String url) {
            try { return fileFor(url).exists(); } catch (Exception e) { return false; }
        }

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
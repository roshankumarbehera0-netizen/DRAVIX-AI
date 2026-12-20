package com.dravix.ai;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.Debug;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;

public class MainActivity extends Activity {

    private static final String START_URL = "https://dravix-ai.pages.dev/chat.html";
    private WebView webView;
    private ProgressBar progressBar;

    /* ---------------- protection ---------------- */

    private void kill() {
        finishAffinity();
        System.exit(0);
    }

    /** Verify the APK is signed with OUR release key — repackaged clones die here. */
    private boolean signatureOk() {
        try {
            long flags = Build.VERSION.SDK_INT >= 28
                    ? PackageManager.GET_SIGNING_CERTIFICATES
                    : PackageManager.GET_SIGNATURES;
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), flags);
            Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                sigs = pi.signingInfo.getApkContentsSigners();
            } else {
                sigs = pi.signatures;
            }
            if (sigs == null || sigs.length == 0) return false;
            byte[] cert = sigs[0].toByteArray();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(cert);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02X", b));
            return BuildConfig.SIGNATURE_HASH.equalsIgnoreCase(sb.toString());
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isRooted() {
        String[] paths = {
                "/system/app/Superuser.apk", "/sbin/su", "/system/bin/su",
                "/system/xbin/su", "/data/local/xbin/su", "/data/local/bin/su",
                "/system/sd/xbin/su", "/system/bin/failsafe/su", "/data/local/su",
                "/su/bin/su", "/magisk", "/sbin/.magisk"
        };
        for (String p : paths) {
            if (new File(p).exists()) return true;
        }
        String tags = Build.TAGS;
        if (tags != null && tags.contains("test-keys")) return true;
        // check PATH for su
        String path = System.getenv("PATH");
        if (path != null) {
            for (String dir : path.split(":")) {
                if (new File(dir, "su").exists()) return true;
            }
        }
        return false;
    }

    private boolean isDebugged() {
        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return true;
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    new FileInputStream("/proc/self/status")));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("TracerPid:")) {
                    int pid = Integer.parseInt(line.substring(10).trim());
                    br.close();
                    return pid != 0;
                }
            }
            br.close();
        } catch (Exception ignored) {}
        return false;
    }

    private boolean isEmulator() {
        String fp = Build.FINGERPRINT;
        String model = Build.MODEL;
        String mfg = Build.MANUFACTURER;
        String product = Build.PRODUCT;
        if (fp != null && (fp.startsWith("generic") || fp.startsWith("unknown")
                || fp.contains("emulator") || fp.contains("sdk"))) return true;
        if (model != null && (model.contains("Emulator") || model.contains("Android SDK")
                || model.contains("google_sdk") || model.contains("sdk_gphone"))) return true;
        if (mfg != null && mfg.toLowerCase().contains("unknown")) return true;
        if (product != null && (product.contains("sdk") || product.contains("emulator"))) return true;
        return false;
    }

    private boolean protectionPass() {
        if (BuildConfig.DEBUG) return true; // checks only in release builds
        return signatureOk() && !isRooted() && !isDebugged() && !isEmulator();
    }

    /* ---------------- activity ---------------- */

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!protectionPass()) {
            kill();
            return;
        }

        FrameLayout root = new FrameLayout(this);
        webView = new WebView(this);
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        // hardening
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSavePassword(false);
        s.setSaveFormData(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false; // keep navigation inside the app
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                progressBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress >= 100) {
                    progressBar.setVisibility(View.GONE);
                } else {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                }
            }
        });

        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 8);
        lp.gravity = android.view.Gravity.TOP;
        root.addView(progressBar, lp);

        setContentView(root);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(START_URL);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        webView.onResume();
    }

    @Override
    protected void onPause() {
        webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        webView.destroy();
        super.onDestroy();
    }
}

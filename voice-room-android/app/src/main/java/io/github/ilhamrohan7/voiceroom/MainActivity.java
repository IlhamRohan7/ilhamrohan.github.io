package io.github.ilhamrohan7.voiceroom;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.Arrays;

public class MainActivity extends Activity {
    static final String HOST = "ilhamrohan7.github.io";
    static final String URL = "https://" + HOST + "/ilhamrohan.github.io/voice-room/";
    WebView web;
    PermissionRequest pending;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (HOST.equals(r.getUrl().getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); // other sites open in the browser
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest r) {
                runOnUiThread(() -> {
                    if (!Uri.parse(URL).getHost().equals(r.getOrigin().getHost())
                            || !Arrays.asList(r.getResources()).contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                        r.deny();
                        return;
                    }
                    pending = r;
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) grant();
                    else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
                });
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        web.loadUrl(URL);
    }

    void grant() {
        pending.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
        pending = null;
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] res) {
        if (code != 1 || pending == null) return;
        if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) grant();
        else { pending.deny(); pending = null; }
    }

    // Called by the page: Android.call(true) on join, Android.call(false) on leave.
    class Bridge {
        @JavascriptInterface
        public void call(boolean on) {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, CallService.class);
                if (!on) stopService(i);
                else if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
                else startService(i);
            });
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else moveTaskToBack(true); // keep the call running instead of closing
    }

    @Override
    protected void onDestroy() {
        stopService(new Intent(this, CallService.class));
        web.destroy();
        super.onDestroy();
    }
}

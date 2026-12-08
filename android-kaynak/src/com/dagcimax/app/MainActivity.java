package com.dagcimax.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.setBackgroundColor(0xFF0A0F16);
        web.setLongClickable(false);
        web.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) { return true; }
        });
        web.setHapticFeedbackEnabled(false);

        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        hideBars();
        askNotifyPermission();
        web.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b,
                                       int ol, int ot, int or2, int ob) {
                applyGestureExclusion();
            }
        });
        web.post(new Runnable() { public void run() { applyGestureExclusion(); } });
        if (state != null) web.restoreState(state);
        else web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    /**
     * Çubukları gizler. Android 11+ üzerinde WindowInsetsController kullanır
     * (yansıma ile, eski SDK'ya karşı derlenebilsin diye); başarısız olursa
     * eski bayraklara düşer. Android 15+ kenardan kenara zorlamasında eski
     * bayraklara güvenilmiyor.
     */
    private void hideBars() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try {
                Object w = getWindow();
                try {
                    w.getClass().getMethod("setDecorFitsSystemWindows", boolean.class)
                            .invoke(w, Boolean.FALSE);
                } catch (Throwable ignored) { }
                Object c = w.getClass().getMethod("getInsetsController").invoke(w);
                if (c != null) {
                    int bars = (Integer) Class.forName("android.view.WindowInsets$Type")
                            .getMethod("systemBars").invoke(null);
                    // BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE = 2
                    c.getClass().getMethod("setSystemBarsBehavior", int.class)
                            .invoke(c, Integer.valueOf(2));
                    c.getClass().getMethod("hide", int.class)
                            .invoke(c, Integer.valueOf(bars));
                    return;
                }
            } catch (Throwable ignored) { }
        }
        web.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) { hideBars(); applyGestureExclusion(); }
    }

    @Override
    protected void onPause() { super.onPause(); web.onPause(); }

    @Override
    protected void onResume() { super.onResume(); web.onResume(); hideBars(); }

    /** Oyundan çağrılan köprü: günlük hatırlatmayı kurar/kaldırır. */
    public class Bridge {
        @android.webkit.JavascriptInterface
        public void scheduleDaily(final String title, final String body) {
            runOnUiThread(new Runnable() { public void run() { setDaily(true, title, body); } });
        }

        @android.webkit.JavascriptInterface
        public void cancelDaily() {
            runOnUiThread(new Runnable() { public void run() { setDaily(false, null, null); } });
        }

        @android.webkit.JavascriptInterface
        public String platform() { return "android"; }

        /** Oyunun ürettiği PNG kartı galeriye kaydeder ve paylaşım menüsünü açar. */
        @android.webkit.JavascriptInterface
        public void shareImage(final String b64, final String name, final String caption) {
            runOnUiThread(new Runnable() {
                public void run() { saveAndShare(b64, name, caption); }
            });
        }
    }

    private android.app.PendingIntent dailyIntent(String title, String body) {
        android.content.Intent i = new android.content.Intent(this, NotifyReceiver.class);
        i.putExtra("t", title);
        i.putExtra("b", body);
        int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= 23) flags |= 0x04000000;
        return android.app.PendingIntent.getBroadcast(this, 41, i, flags);
    }

    private void setDaily(boolean on, String title, String body) {
        try {
            android.app.AlarmManager am =
                    (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            android.app.PendingIntent pi = dailyIntent(title, body);
            am.cancel(pi);
            if (!on) return;
            NotifyReceiver.ensureChannel(this);
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.set(java.util.Calendar.HOUR_OF_DAY, 19);
            cal.set(java.util.Calendar.MINUTE, 30);
            cal.set(java.util.Calendar.SECOND, 0);
            if (cal.getTimeInMillis() <= System.currentTimeMillis())
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
            am.setRepeating(android.app.AlarmManager.RTC,
                    cal.getTimeInMillis(), android.app.AlarmManager.INTERVAL_DAY, pi);
        } catch (Throwable ignored) {
        }
    }

    private void saveAndShare(String b64, String name, String caption) {
        try {
            byte[] data = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
            android.net.Uri uri = null;

            if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.content.ContentValues cv = new android.content.ContentValues();
                cv.put("_display_name", name);
                cv.put("mime_type", "image/png");
                cv.put("relative_path", "Pictures/DagciMax");
                cv.put("is_pending", 1);
                android.content.ContentResolver cr = getContentResolver();
                uri = cr.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    java.io.OutputStream os = cr.openOutputStream(uri);
                    os.write(data);
                    os.close();
                    android.content.ContentValues done = new android.content.ContentValues();
                    done.put("is_pending", 0);
                    cr.update(uri, done, null, null);
                }
            } else {
                java.io.File dir = getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
                java.io.File f = new java.io.File(dir, name);
                java.io.FileOutputStream fo = new java.io.FileOutputStream(f);
                fo.write(data);
                fo.close();
            }

            if (uri != null) {
                android.content.Intent send = new android.content.Intent(android.content.Intent.ACTION_SEND);
                send.setType("image/png");
                send.putExtra(android.content.Intent.EXTRA_STREAM, uri);
                send.putExtra(android.content.Intent.EXTRA_TEXT, caption);
                send.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(android.content.Intent.createChooser(send, caption));
            } else {
                android.widget.Toast.makeText(MainActivity.this,
                        "Kart kaydedildi", android.widget.Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            android.widget.Toast.makeText(MainActivity.this,
                    "Kart kaydedilemedi", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void askNotifyPermission() {
        try {
            if (android.os.Build.VERSION.SDK_INT < 33) return;
            String p = "android.permission.POST_NOTIFICATIONS";
            if (checkSelfPermission(p) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{p}, 7);
        } catch (Throwable ignored) {
        }
    }

    private long lastBack = 0;

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) { web.goBack(); return; }
        long now = System.currentTimeMillis();
        if (now - lastBack < 2000) { super.onBackPressed(); return; }
        lastBack = now;
        android.widget.Toast.makeText(this, "\u00c7\u0131kmak i\u00e7in tekrar geri bas", android.widget.Toast.LENGTH_SHORT).show();
    }

    /** Kenar kayd\u0131rma hareketleri oyunu kapatmas\u0131n: kenar \u015feritlerini uygulamaya ay\u0131r. */
    private void applyGestureExclusion() {
        try {
            if (android.os.Build.VERSION.SDK_INT < 29) return;
            int w = web.getWidth(), h = web.getHeight();
            if (w <= 0 || h <= 0) return;
            float d = getResources().getDisplayMetrics().density;
            int band = (int) (56 * d);
            if (band > w / 3) band = w / 3;
            int top = (int) (h * 0.18f);
            int bottom = (int) (h * 0.92f);
            java.util.List<android.graphics.Rect> rects = new java.util.ArrayList<android.graphics.Rect>();
            rects.add(new android.graphics.Rect(0, top, band, bottom));
            rects.add(new android.graphics.Rect(w - band, top, w, bottom));
            java.lang.reflect.Method m = View.class.getMethod("setSystemGestureExclusionRects", java.util.List.class);
            m.invoke(web, rects);
        } catch (Throwable ignored) {
        }
    }
}

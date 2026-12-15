package com.baselghanem.driveos;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.function.BiConsumer;
import org.json.JSONArray;
import org.json.JSONObject;

final class SakinahPanel {
    static final String URL = "https://baselghanem.github.io/Quran/";
    private final Activity activity;
    private final FrameLayout shell;
    private final View dashboard;
    private final BiConsumer<Boolean,SakinahTicker.Sample> verseSink;
    private WebView player;
    private LinearLayout panel;
    private String script;
    private boolean hadVerse, playback;
    private boolean showing, pending, destroyed;
    private long previousPoll, pollGeneration;
    private final android.os.Handler timer = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (destroyed || player == null) return;
            if (!pending && allowed(player.getUrl())) {
                WebView active = player;
                pending = true;
                final long generation = ++pollGeneration;
                previousPoll = android.os.SystemClock.elapsedRealtime();
                active.evaluateJavascript(script, result -> {
                    if (destroyed || player != active || generation != pollGeneration) return;
                    pending = false;
                    if(allowed(active.getUrl()))decode(result);else setPlayback(false,null);
                });
            } else if (!allowed(player.getUrl()) || android.os.SystemClock.elapsedRealtime() - previousPoll > 1800) {
                pending=false;pollGeneration++;
                setPlayback(allowed(player.getUrl())&&playback,null);
            }
            timer.postDelayed(this, 200);
        }
    };

    SakinahPanel(Activity activity, FrameLayout shell, View dashboard, BiConsumer<Boolean,SakinahTicker.Sample> verseSink) {
        this.activity=activity; this.shell=shell; this.dashboard=dashboard; this.verseSink=verseSink;
    }
    private int dp(int x) { return Math.round(x * activity.getResources().getDisplayMetrics().density); }
    private static boolean allowed(String url) {
        if (url == null) return false;
        Uri u = Uri.parse(url);
        return "https".equals(u.getScheme()) && "baselghanem.github.io".equals(u.getEncodedAuthority()) &&
            ("/Quran/".equals(u.getEncodedPath()) || "/Quran/index.html".equals(u.getEncodedPath()));
    }
    private void decode(String result) {
        boolean playing=false;
        SakinahTicker.Sample verse=null;
        try {
            if(result!=null&&result.length()<=24000){
                Object value=new JSONArray("["+result+"]").get(0);
                if(value instanceof String&&!((String)value).isEmpty()){
                    JSONObject data=new JSONObject((String)value);
                    playing=data.optBoolean("playing");
                    String key=data.optString("key"),text=data.optString("text");
                    long elapsed=data.optLong("elapsed",-1),duration=data.optLong("duration",0);
                    double rate=data.optDouble("rate",0);
                    if(playing&&key.matches("[0-9]{1,3}:[0-9]{1,3}")&&!text.isEmpty()&&text.length()<=2000&&
                       elapsed>=0&&duration>0&&duration<=1800000&&elapsed<duration&&rate>0&&rate<=4)
                        verse=new SakinahTicker.Sample(key,text,elapsed,duration,(float)rate);
                }
            }
        }catch(Exception ignored){}
        setPlayback(playing,verse);
    }
    private void setPlayback(boolean playing,SakinahTicker.Sample verse) {
        if(playback==playing&&verse==null&&!hadVerse)return;
        playback=playing;hadVerse=verse!=null;
        verseSink.accept(playing,verse);
    }
    boolean open() {
        if (destroyed) return false;
        if (panel == null) {
            try { initialize(); }
            catch (RuntimeException ex) { disposePlayer(); return false; }
        }
        showing = true;
        panel.bringToFront();
        panel.setDescendantFocusability(LinearLayout.FOCUS_AFTER_DESCENDANTS);
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        dashboard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        return true;
    }
    boolean hide() {
        if (!showing || panel == null) return false;
        showing = false;
        dashboard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        dashboard.bringToFront();
        panel.clearFocus();
        panel.setDescendantFocusability(LinearLayout.FOCUS_BLOCK_DESCENDANTS);
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        return true;
    }
    private void initialize() {
        try (InputStream source=activity.getAssets().open("sakinah-now-playing.js");
             ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] bytes=new byte[4096]; int n;
            while ((n=source.read(bytes)) != -1) out.write(bytes,0,n);
            script=out.toString("UTF-8");
        } catch (java.io.IOException badAsset) { throw new IllegalStateException(badAsset); }
        panel = new LinearLayout(activity) {
            @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
                return showing && super.dispatchTouchEvent(event);
            }
            @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
                return showing && super.dispatchGenericMotionEvent(event);
            }
        };
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.rgb(11,24,30));
        TextView done = new TextView(activity);
        done.setText("رجوع الى القيادة");
        done.setTextColor(Color.rgb(223,249,244));
        done.setTextSize(17);
        done.setGravity(Gravity.CENTER);
        done.setBackgroundColor(Color.rgb(22,56,58));
        done.setOnClickListener(v -> hide());
        panel.addView(done,new LinearLayout.LayoutParams(-1,dp(48)));
        player = new WebView(activity);
        player.setBackgroundColor(Color.rgb(11,24,30));
        player.getSettings().setJavaScriptEnabled(true);
        player.getSettings().setDomStorageEnabled(true);
        player.getSettings().setMediaPlaybackRequiresUserGesture(true);
        player.getSettings().setAllowFileAccess(false);
        player.getSettings().setAllowContentAccess(false);
        player.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        player.getSettings().setSupportMultipleWindows(false);
        player.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !allowed(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { return !allowed(url); }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                setPlayback(false,null);
                if (!allowed(url)) view.stopLoading();
            }
            @Override public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
                disposePlayer();
                return true;
            }
        });
        panel.addView(player,new LinearLayout.LayoutParams(-1,0,1));
        shell.addView(panel,new FrameLayout.LayoutParams(-1,-1));
        player.loadUrl(URL);
        timer.post(poll);
    }
    private void disposePlayer() {
        hide();
        timer.removeCallbacks(poll);
        if (panel != null) shell.removeView(panel);
        if (player != null) { panel.removeView(player); player.destroy(); }
        panel=null; player=null; pending=false;
        setPlayback(false,null);
    }
    void close() { destroyed=true;disposePlayer(); }
}
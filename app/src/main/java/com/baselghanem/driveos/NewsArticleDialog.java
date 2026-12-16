package com.baselghanem.driveos;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayInputStream;
import java.util.function.BooleanSupplier;

/** Show the source page in place, without scripts, file access, off-origin assets or article links. */
final class NewsArticleDialog {
    private final Activity activity;
    private final Typeface arabic;
    private final BooleanSupplier canRead;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private AlertDialog active;
    NewsArticleDialog(Activity activity,Typeface arabic,BooleanSupplier canRead){
        this.activity=activity;this.arabic=arabic;this.canRead=canRead;
    }
    void open(NewsArticle item,boolean preview){
        if(!canRead.getAsBoolean()||activity.isFinishing()||activity.isDestroyed())return;
        if(!preview&&!JordanNewsFeed.local(item.url))return;
        close();
        if(preview){
            active=new AlertDialog.Builder(activity).setTitle(item.title)
                .setMessage("هيدا مثال لطريقة عرض الخبر. على شاشة السيارة بيظهر الخبر من موقع الوكيل الاخباري.")
                .setPositiveButton("اغلاق",null).create();
            active.setOnDismissListener(d->active=null);active.show();
            return;
        }
        LinearLayout body=new LinearLayout(activity);body.setOrientation(LinearLayout.VERTICAL);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView info=new TextView(activity);info.setTypeface(arabic);info.setTextSize(15);
        int p=Math.round(14*activity.getResources().getDisplayMetrics().density);
        info.setPadding(p,p,p,p);info.setText(JordanNewsFeed.SOURCE+" · جاري فتح الصفحة الاصلية");
        body.addView(info,new LinearLayout.LayoutParams(-1,-2));
        final WebView web;
        try{web=new WebView(activity);}catch(RuntimeException unavailable){
            active=new AlertDialog.Builder(activity).setTitle(item.title)
                .setMessage(fallback(item)).setPositiveButton("اغلاق",null).create();
            active.setOnDismissListener(d->active=null);active.show();ui.post(guard);
            return;
        }
        body.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(false);settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(false);settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setLoadWithOverviewMode(true);settings.setUseWideViewPort(true);
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        final Runnable timeout=()->{
            web.stopLoading();web.setVisibility(View.GONE);info.setText(fallback(item));
        };
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
            @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){
                String url=request.getUrl().toString();
                if(!"GET".equals(request.getMethod())||!JordanNewsFeed.source(url)||request.isForMainFrame()&&!item.url.equals(url))
                    return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
                return null;
            }
            @Override public void onPageFinished(WebView view,String url){
                ui.removeCallbacks(timeout);
                if(web.getVisibility()==View.VISIBLE)info.setText(JordanNewsFeed.SOURCE+" · الصفحة الاصلية");
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){
                if(request.isForMainFrame())failed();
            }
            @Override public void onReceivedHttpError(WebView view,WebResourceRequest request,WebResourceResponse error){
                if(request.isForMainFrame())failed();
            }
            private void failed(){ui.removeCallbacks(timeout);web.setVisibility(View.GONE);info.setText(fallback(item));}
        });
        AlertDialog dialog=new AlertDialog.Builder(activity).setTitle(item.title).setView(body)
            .setPositiveButton("اغلاق",null).create();
        active=dialog;dialog.setOnDismissListener(d->{
            ui.removeCallbacks(guard);ui.removeCallbacks(timeout);web.stopLoading();body.removeView(web);web.destroy();
            if(active==dialog)active=null;
        });
        dialog.show();
        if(dialog.getWindow()!=null){
            android.graphics.Rect screen=new android.graphics.Rect();
            activity.getWindow().getDecorView().getWindowVisibleDisplayFrame(screen);
            dialog.getWindow().setLayout(Math.max(1,screen.width()-2*p),Math.max(1,screen.height()-2*p));
        }
        ui.postDelayed(timeout,8500);web.loadUrl(item.url);
        ui.post(guard);
    }
    private String fallback(NewsArticle item){
        return JordanNewsFeed.SOURCE+" · تعذر فتح الصفحة الاصلية"
            +(item.excerpt.isEmpty()?"":"\n\n"+item.excerpt)+"\n\n"+item.url;
    }
    private final Runnable guard=new Runnable(){
        @Override public void run(){
            if(active==null)return;
            if(!canRead.getAsBoolean()){close();return;}
            ui.postDelayed(this,250);
        }
    };
    void check(){if(active!=null&&!canRead.getAsBoolean())close();}
    void close(){
        ui.removeCallbacks(guard);
        if(active!=null){AlertDialog dialog=active;active=null;dialog.dismiss();}
    }
}

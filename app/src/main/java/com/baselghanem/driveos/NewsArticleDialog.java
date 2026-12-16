package com.baselghanem.driveos;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ScrollView;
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
import java.util.function.Supplier;

/** Show the source page in place, without scripts, file access, off-origin assets or article links. */
final class NewsArticleDialog {
    private final Activity activity;
    private final Typeface arabic;
    private final BooleanSupplier canRead,navigating;
    private final Supplier<View> navigationSurface;
    private final Supplier<String[]> navigationStatus;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private Dialog active;
    private LinearLayout navigationStrip;
    private TextView nextTurn, distanceAndSpeed;
    private boolean wasNavigating,placed;
    NewsArticleDialog(Activity activity,Typeface arabic,BooleanSupplier canRead,BooleanSupplier navigating,
                      Supplier<View> navigationSurface,Supplier<String[]> navigationStatus){
        this.activity=activity;this.arabic=arabic;this.canRead=canRead;this.navigating=navigating;
        this.navigationSurface=navigationSurface;this.navigationStatus=navigationStatus;
    }
    void open(NewsArticle item,boolean preview){
        if(!canRead.getAsBoolean()||activity.isFinishing()||activity.isDestroyed())return;
        if(!preview&&!JordanNewsFeed.local(item.url))return;
        close();
        Dialog dialog=new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        active=dialog;placed=false;
        dialog.setOnDismissListener(d->{if(active==dialog){ui.removeCallbacks(guard);active=null;}});
        LinearLayout surface=new LinearLayout(activity);
        surface.setOrientation(LinearLayout.VERTICAL);
        surface.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        surface.setBackground(rounded(0xff112129,20,0xff35615f));
        surface.setClipToOutline(true);
        LinearLayout mast=new LinearLayout(activity);
        mast.setGravity(Gravity.CENTER_VERTICAL);
        mast.setPadding(dp(18),dp(8),dp(18),dp(6));
        TextView source=label(preview?"معاينة الخبر":JordanNewsFeed.SOURCE,14,0xff81dfd2);
        mast.addView(source,new LinearLayout.LayoutParams(0,-2,1));
        Button done=new Button(activity);
        done.setText("اغلاق");done.setTypeface(arabic);
        done.setTextSize(15);done.setTextColor(0xffeafff9);
        done.setBackground(rounded(0xff234046,12,0xff4d8a84));
        done.setMinHeight(dp(48));done.setContentDescription("اغلاق نافذة الخبر");
        done.setOnClickListener(v->close());
        mast.addView(done,new LinearLayout.LayoutParams(dp(100),dp(48)));
        surface.addView(mast,new LinearLayout.LayoutParams(-1,-2));
        navigationStrip=new LinearLayout(activity);navigationStrip.setOrientation(LinearLayout.VERTICAL);
        nextTurn=label("",16,0xffddfff7);distanceAndSpeed=label("",14,0xff81dfd2);
        nextTurn.setMaxLines(2);nextTurn.setEllipsize(android.text.TextUtils.TruncateAt.END);
        navigationStrip.addView(nextTurn,new LinearLayout.LayoutParams(-1,-2));
        navigationStrip.addView(distanceAndSpeed,new LinearLayout.LayoutParams(-1,-2));
        navigationStrip.setPadding(dp(16),dp(5),dp(16),dp(5));
        navigationStrip.setBackgroundColor(0xff1c393c);navigationStrip.setVisibility(View.GONE);
        surface.addView(navigationStrip,new LinearLayout.LayoutParams(-1,-2));
        TextView headline=label(item.title,24,0xfff0f7f7);
        headline.setMaxLines(2);headline.setEllipsize(android.text.TextUtils.TruncateAt.END);
        headline.setPadding(dp(18),0,dp(18),dp(9));
        surface.addView(headline,new LinearLayout.LayoutParams(-1,-2));
        View divider=new View(activity);divider.setBackgroundColor(0xff3b7673);
        surface.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        FrameLayout reader=new FrameLayout(activity);
        surface.addView(reader,new LinearLayout.LayoutParams(-1,0,1));
        ScrollView message=new ScrollView(activity);
        message.setFillViewport(true);
        TextView info=label(preview
            ?"هي معاينة تجريبية لواجهة القراءة. على شاشة السيارة، بيظهر خبر الوكيل نفسه بهالمكان."
            :"عم تفتح الصفحة الاصلية…",18,0xffc3d8d6);
        info.setPadding(dp(20),dp(18),dp(20),dp(18));
        message.addView(info,new ScrollView.LayoutParams(-1,-2));
        reader.addView(message,new FrameLayout.LayoutParams(-1,-1));
        dialog.setContentView(surface);
        if(preview){show(dialog);return;}
        final WebView web;
        try{web=new WebView(activity);}catch(RuntimeException unavailable){
            info.setText(fallback(item));show(dialog);
            return;
        }
        web.setVisibility(View.INVISIBLE);
        reader.addView(web,new FrameLayout.LayoutParams(-1,-1));
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(false);settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(false);settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setLoadWithOverviewMode(true);settings.setUseWideViewPort(true);
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        final Runnable timeout=()->{
            web.stopLoading();web.setVisibility(View.GONE);message.setVisibility(View.VISIBLE);info.setText(fallback(item));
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
                if(web.getVisibility()!=View.GONE){message.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);}
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){
                if(request.isForMainFrame())failed();
            }
            @Override public void onReceivedHttpError(WebView view,WebResourceRequest request,WebResourceResponse error){
                if(request.isForMainFrame())failed();
            }
            private void failed(){ui.removeCallbacks(timeout);web.setVisibility(View.GONE);message.setVisibility(View.VISIBLE);info.setText(fallback(item));}
        });
        dialog.setOnDismissListener(d->{
            ui.removeCallbacks(timeout);web.stopLoading();reader.removeView(web);web.destroy();
            if(active==dialog){ui.removeCallbacks(guard);active=null;}
        });
        show(dialog);
        ui.postDelayed(timeout,8500);web.loadUrl(item.url);
    }
    private void show(Dialog dialog){
        dialog.show();
        if(dialog.getWindow()!=null)
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        updatePlacement();
        ui.post(guard);
    }
    private void updatePlacement(){
        Dialog dialog=active;
        if(dialog==null||dialog.getWindow()==null)return;
        boolean nav=navigating.getAsBoolean();
        if(!placed||wasNavigating!=nav){
            placed=true;wasNavigating=nav;
            Window window=dialog.getWindow();
            android.graphics.Rect screen=new android.graphics.Rect(),maneuver=new android.graphics.Rect();
            activity.getWindow().getDecorView().getWindowVisibleDisplayFrame(screen);
            View anchor=navigationSurface.get();
            int side=0;
            if(nav&&anchor!=null&&anchor.getGlobalVisibleRect(maneuver)){
                // Reserve the complete maneuver/speed surface, plus separation from the reader.
                int room=screen.right-maneuver.right-2*dp(14);
                side=NewsArticleVisibility.sideWidth(screen.width(),screen.height(),room,dp(280),dp(650));
            }
            WindowManager.LayoutParams layout=window.getAttributes();
            layout.width=side>0?side:Math.min(dp(940),Math.max(1,screen.width()-2*dp(14)));
            layout.height=Math.max(1,screen.height()-2*dp(14));
            layout.gravity=side>0?Gravity.RIGHT|Gravity.CENTER_VERTICAL:Gravity.CENTER;
            layout.x=side>0?dp(14):0;
            if(nav){
                layout.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
                if(side>0)layout.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
                else layout.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
            }else {
                layout.flags=(layout.flags|WindowManager.LayoutParams.FLAG_DIM_BEHIND)&~WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
                layout.dimAmount=.62f;
            }
            window.setAttributes(layout);
            navigationStrip.setVisibility(nav&&side==0?View.VISIBLE:View.GONE);
        }
        if(navigationStrip.getVisibility()==View.VISIBLE){
            String[] status=navigationStatus.get();
            if(!status[0].contentEquals(nextTurn.getText()))nextTurn.setText(status[0]);
            if(!status[1].contentEquals(distanceAndSpeed.getText()))distanceAndSpeed.setText(status[1]);
        }
    }
    private int dp(int value){return Math.round(value*activity.getResources().getDisplayMetrics().density);}
    private TextView label(String text,int size,int color){
        TextView view=new TextView(activity);view.setText(text);view.setTypeface(arabic);
        view.setTextSize(size);view.setTextColor(color);view.setTextDirection(View.TEXT_DIRECTION_RTL);
        return view;
    }
    private GradientDrawable rounded(int fill,int radius,int border){
        GradientDrawable shape=new GradientDrawable();shape.setColor(fill);
        shape.setCornerRadius(dp(radius));shape.setStroke(dp(1),border);return shape;
    }
    private String fallback(NewsArticle item){
        return JordanNewsFeed.SOURCE+" · تعذر فتح الصفحة الاصلية"
            +(item.excerpt.isEmpty()?"":"\n\n"+item.excerpt)+"\n\n"+item.url;
    }
    private final Runnable guard=new Runnable(){
        @Override public void run(){
            if(active==null)return;
            if(!canRead.getAsBoolean()){close();return;}
            updatePlacement();
            ui.postDelayed(this,250);
        }
    };
    void check(){if(active!=null){if(!canRead.getAsBoolean())close();else updatePlacement();}}
    void close(){
        ui.removeCallbacks(guard);
        if(active!=null){Dialog dialog=active;active=null;dialog.dismiss();}
    }
}

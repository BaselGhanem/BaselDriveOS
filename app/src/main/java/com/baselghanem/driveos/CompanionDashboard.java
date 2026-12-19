package com.baselghanem.driveos;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ProgressBar;

/** Phone-only dashboard. The connection state is supplied by the authenticated session. */
final class CompanionDashboard {
    private static final int TEAL=0xff58e4d5, WHITE=0xffeff9f8, MUTED=0xffa2bebf, AMBER=0xffffd49b;
    private final Activity a;
    private final ScrollView scroll;
    private final TextView connection, battery, charging, location, sync;
    private final ProgressBar batteryBar;
    private final Typeface arabic;
    private boolean closed;
    private final Runnable timer=new Runnable() {
        @Override public void run() {
            if(closed || a.isFinishing()) return;
            refresh();
            scroll.postDelayed(this,3500);
        }
    };

    CompanionDashboard(Activity a,Runnable pairing,Runnable permissions,Runnable diagnostics,
                       Runnable update,Runnable disconnect,Runnable mapsAccess,Runnable destinations) {
        this.a=a;
        Typeface font;
        try { font=Typeface.createFromAsset(a.getAssets(),"Almarai-Regular.ttf"); }
        catch(RuntimeException e) { font=Typeface.create("sans-serif",Typeface.NORMAL); }
        arabic=font;
        scroll=new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setFitsSystemWindows(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff0a2428,0xff07171a,0xff060e13}));
        FrameLayout frame=new FrameLayout(a);
        scroll.addView(frame,new ScrollView.LayoutParams(-1,-2));
        LinearLayout body=column();
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        body.setPadding(dp(18),dp(22),dp(18),dp(22));
        FrameLayout.LayoutParams bodyParams=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        int window=a.getResources().getConfiguration().screenWidthDp;
        if(window>640) bodyParams.width=dp(600);
        frame.addView(body,bodyParams);

        TextView wordmark=text("BASEL DRIVE",24,WHITE,true);
        wordmark.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        wordmark.setLetterSpacing(.16f);
        wordmark.setGravity(Gravity.CENTER);
        body.addView(wordmark);
        TextView signature=text("COMPANION   /   DESIGNED BY BASEL GHANEM",10,TEAL,true);
        signature.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        signature.setLetterSpacing(.12f);
        signature.setGravity(Gravity.CENTER);
        body.addView(signature);
        LinearLayout intro=column();
        intro.setPadding(0,dp(22),0,dp(12));
        intro.addView(text("اهلا باسل",31,WHITE,true));
        intro.addView(text("رفيقك على الطريق",14,MUTED,false));
        body.addView(intro);

        FrameLayout hero=new FrameLayout(a);
        hero.setBackground(panel(true));
        hero.setClipToOutline(true);
        body.addView(hero,new LinearLayout.LayoutParams(-1,dp(176)));
        hero.addView(new Silhouette(a),new FrameLayout.LayoutParams(-1,-1));
        LinearLayout heroCopy=column();
        heroCopy.setGravity(Gravity.RIGHT);
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP|Gravity.RIGHT);
        cp.setMargins(dp(14),dp(14),dp(16),0);
        hero.addView(heroCopy,cp);
        TextView kicker=text("مرابك الرقمي",13,TEAL,true);
        heroCopy.addView(kicker);
        TextView car=text("BASEL DRIVE",24,WHITE,true);
        car.setTypeface(Typeface.create("sans-serif-medium",Typeface.ITALIC));
        car.setLetterSpacing(.07f);
        heroCopy.addView(car);
        connection=text("",12,AMBER,true);
        connection.setText("●  السيارة غير متصلة");
        connection.setPadding(dp(11),dp(5),dp(11),dp(5));
        connection.setBackground(outline(0xff11282c,0xff357272,20));
        LinearLayout.LayoutParams chipP=new LinearLayout.LayoutParams(-2,-2);
        chipP.topMargin=dp(6);
        heroCopy.addView(connection,chipP);
        TextView open=text("ربط السيارة  ‹",15,WHITE,true);
        open.setGravity(Gravity.CENTER);
        open.setBackground(new RippleDrawable(ColorStateList.valueOf(0x334de8d6),
                outline(0xff087675,0xff33a6a1,13),null));
        FrameLayout.LayoutParams pOpen=new FrameLayout.LayoutParams(dp(132),dp(48),Gravity.BOTTOM|Gravity.RIGHT);
        pOpen.setMargins(0,0,dp(14),dp(13));
        hero.addView(open,pOpen);
        open.setOnClickListener(v->pairing.run());

        LinearLayout preview=tile(true);
        preview.addView(text("معاينة شاشة السيارة  ‹",19,TEAL,true));
        preview.addView(text("شوف شكل التطبيق وجربه بدون اقتران",14,WHITE,false));
        preview.setFocusable(true);
        preview.setContentDescription("معاينة شاشة السيارة");
        preview.setOnClickListener(v->VehiclePreviewActivity.open(a));
        append(body,preview,11);

        TextView shortcuts=text("البيت والشغل والاماكن المفضلة  ‹",16,WHITE,true);
        shortcuts.setGravity(Gravity.CENTER);
        shortcuts.setBackground(new RippleDrawable(ColorStateList.valueOf(0x334de8d6),outline(0xff133337,0xff327a7b,14),null));
        LinearLayout.LayoutParams destParams=new LinearLayout.LayoutParams(-1,dp(48));destParams.topMargin=dp(11);
        body.addView(shortcuts,destParams);shortcuts.setOnClickListener(v->destinations.run());
        TextView voice=text("الملاحة بصوتي  ‹",16,WHITE,true);
        voice.setGravity(Gravity.CENTER);
        voice.setBackground(new RippleDrawable(ColorStateList.valueOf(0x334de8d6),outline(0xff133337,0xff327a7b,14),null));
        LinearLayout.LayoutParams voiceParams=new LinearLayout.LayoutParams(-1,dp(48));voiceParams.topMargin=dp(8);
        body.addView(voice,voiceParams);voice.setOnClickListener(v->VoiceStudioActivity.open(a));

        LinearLayout metrics=row();
        append(body,metrics,11);
        LinearLayout power=tile(false), gps=tile(false);
        weighted(metrics,power,0);
        weighted(metrics,gps,9);
        power.addView(text("بطارية الهاتف",13,MUTED,true));
        battery=text("—",29,WHITE,true);
        power.addView(battery);
        charging=text("",12,TEAL,false);
        power.addView(charging);
        batteryBar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        batteryBar.setMax(100);
        batteryBar.setProgressTintList(ColorStateList.valueOf(TEAL));
        batteryBar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff2e4a4c));
        power.addView(batteryBar,new LinearLayout.LayoutParams(-1,dp(12)));
        gps.addView(text("مشاركة الموقع",13,MUTED,true));
        location=text("",18,WHITE,true);
        gps.addView(location);
        TextView permissionHint=text("ادارة الاذن  ‹",12,TEAL,false);
        gps.addView(permissionHint);
        gps.setOnClickListener(v->permissions.run());
        gps.setFocusable(true);
        gps.setContentDescription("ادارة اذن مشاركة الموقع");

        LinearLayout transfer=tile(true);
        append(body,transfer,10);
        transfer.addView(text("مزامنة البيانات",15,TEAL,true));
        sync=text("بانتظار الاقتران",14,WHITE,false);
        sync.setMaxLines(2);
        sync.setEllipsize(TextUtils.TruncateAt.END);
        transfer.addView(sync);

        LinearLayout maps=tile(false);
        maps.setContentDescription("ارشادات خرائط Google");
        maps.addView(text("ارشادات خرائط Google  ‹",16,TEAL,true));
        maps.addView(text("اظهار اللفة القادمة من ملاحة هاتفك",13,MUTED,false));
        maps.setOnClickListener(v->mapsAccess.run());
        append(body,maps,10);
        LinearLayout actions=row();
        append(body,actions,10);
        weighted(actions,action("◇","التشخيص",diagnostics),0);
        weighted(actions,action("⇧","التحديثات",update),8);
        weighted(actions,action("↻","اتصال / ايقاف مؤقت",disconnect),8);

        TextView foot=text("اتصال محلي مشفر  /  "+BuildConfig.VERSION_NAME,11,MUTED,false);
        foot.setGravity(Gravity.CENTER);
        append(body,foot,13);
        timer.run();
    }

    View view() { return scroll; }

    void status(String value,boolean linked) {
        connection.setText(linked?"●  اتصال مشفر":"●  السيارة غير متصلة");
        connection.setTextColor(linked?TEAL:AMBER);
        sync.setText(value);
        refresh();
    }

    private void refresh() {
        Intent info=a.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(info!=null) {
            int level=info.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
            int scale=info.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
            int pct=level>=0&&scale>0 ? Math.min(100,Math.round(100f*level/scale)) : -1;
            battery.setText(pct>=0?pct+"%":"—");
            batteryBar.setProgress(Math.max(0,pct));
            int mode=info.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
            charging.setText(mode==BatteryManager.BATTERY_STATUS_CHARGING?"قيد الشحن":
                mode==BatteryManager.BATTERY_STATUS_FULL?"ممتلئة":
                mode==BatteryManager.BATTERY_STATUS_UNKNOWN?"حالة الشحن غير متاحة":"لا تشحن");
        } else {
            battery.setText("—"); charging.setText("غير متاحة"); batteryBar.setProgress(0);
        }
        boolean precise=a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
        boolean approx=a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;
        location.setText(precise?"اذن دقيق":approx?"اذن تقريبي":"غير مسموح");
    }

    void close() { closed=true; scroll.removeCallbacks(timer); }

    private int dp(float n) { return Math.round(n*a.getResources().getDisplayMetrics().density); }
    private LinearLayout column() {
        LinearLayout l=new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout row() {
        LinearLayout l=new LinearLayout(a); l.setOrientation(LinearLayout.HORIZONTAL); return l;
    }
    private void append(LinearLayout into,View child,int top) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(top); into.addView(child,p);
    }
    private void weighted(LinearLayout into,View child,int gap) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
        lp.setMarginStart(dp(gap)); into.addView(child,lp);
    }
    private TextView text(String s,int sp,int c,boolean bold) {
        TextView t=new TextView(a);
        t.setText(s); t.setTextSize(sp); t.setTextColor(c);
        t.setTypeface(arabic,bold?Typeface.BOLD:Typeface.NORMAL);
        t.setGravity(Gravity.START); t.setIncludeFontPadding(true);
        return t;
    }
    private GradientDrawable outline(int fill,int stroke,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(fill);
        d.setCornerRadius(dp(radius)); d.setStroke(dp(1),stroke); return d;
    }
    private GradientDrawable panel(boolean lit) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            lit?new int[]{0xff1c3b3d,0xff0b242a,0xff0b151b}:new int[]{0xff152e32,0xff0c1a20});
        d.setCornerRadius(dp(20));
        d.setStroke(dp(1),lit?0xff3a7474:0xff27464b);
        return d;
    }
    private LinearLayout tile(boolean lit) {
        LinearLayout p=column();
        p.setPadding(dp(13),dp(10),dp(13),dp(11));
        p.setBackground(panel(lit)); return p;
    }
    private View action(String glyph,String name,Runnable run) {
        LinearLayout tile=tile(false); tile.setPadding(dp(4),dp(8),dp(4),dp(8));
        tile.setMinimumHeight(dp(68)); tile.setGravity(Gravity.CENTER);
        tile.setBackground(new RippleDrawable(ColorStateList.valueOf(0x334de8d6),panel(false),null));
        TextView icon=text(glyph,21,TEAL,true); icon.setGravity(Gravity.CENTER);
        TextView caption=text(name,12,WHITE,true); caption.setGravity(Gravity.CENTER);
        tile.addView(icon); tile.addView(caption);
        tile.setContentDescription(name); tile.setFocusable(true);
        tile.setOnClickListener(v->run.run()); return tile;
    }

    /** Original vector car illustration, not a mock status or a fetched vehicle image. */
    private static final class Silhouette extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Silhouette(Activity a) { super(a); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float sc=Math.min(getWidth()/330f,getHeight()/176f);
            c.save();
            c.translate(0,getHeight()-176*sc); c.scale(sc,sc);
            p.setStyle(Paint.Style.FILL); p.setShader(new RadialGradient(104,124,133,
                new int[]{0x6638e6d7,0x2433afa7,0x0033afa7},new float[]{0,.45f,1},Shader.TileMode.CLAMP));
            c.drawRect(0,0,280,176,p); p.setShader(null);
            for(int i=0;i<4;i++) {
                p.setColor(0x1535d6c7); p.setStrokeWidth(1);
                c.drawLine(0,150+i*5,263-i*16,140+i*7,p);
            }
            p.setColor(0xff061118); c.drawOval(-7,136,209,160,p);
            Path car=new Path();
            car.moveTo(-12,137); car.cubicTo(-8,122,13,114,36,109);
            car.cubicTo(64,81,88,81,117,84); car.cubicTo(143,88,153,98,166,107);
            car.cubicTo(189,111,205,116,211,126); car.lineTo(212,143);
            car.lineTo(192,147); car.cubicTo(185,127,166,126,155,149);
            car.lineTo(56,149); car.cubicTo(45,128,28,129,20,149);
            car.lineTo(-12,145); car.close();
            p.setShader(new LinearGradient(63,81,118,151,new int[]{0xff67ccc9,0xff1e545c,0xff0b222c,0xff060b10},null,Shader.TileMode.CLAMP));
            c.drawPath(car,p); p.setShader(null);
            p.setColor(0xff467b81); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f); c.drawPath(car,p);
            Path glass=new Path(); glass.moveTo(49,108); glass.cubicTo(74,86,101,86,122,89);
            glass.cubicTo(135,91,149,98,158,107); glass.close();
            p.setStyle(Paint.Style.FILL); p.setColor(0xff0b292e); c.drawPath(glass,p);
            p.setStyle(Paint.Style.STROKE); p.setColor(0xff67d5cf); p.setStrokeWidth(.9f); c.drawPath(glass,p);
            p.setStrokeWidth(1); p.setColor(0xff4c9da0);
            c.drawLine(103,89,107,108,p); c.drawLine(38,116,161,116,p);
            for(int x:new int[]{38,174}) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xff081014); c.drawCircle(x,145,15,p);
                p.setStyle(Paint.Style.STROKE); p.setColor(0xff3a6770); p.setStrokeWidth(2); c.drawCircle(x,145,10,p);
                p.setStrokeWidth(.8f); for(int i=0;i<8;i++) {
                    double angle=i*Math.PI/4; c.drawLine(x,145,x+(float)Math.cos(angle)*8,145+(float)Math.sin(angle)*8,p);
                }
            }
            p.setColor(0xff9dfbf4); p.setStrokeWidth(3); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(188,120,201,123,p);
            p.setColor(0xfffd6b6c); p.setStrokeWidth(2); c.drawLine(0,125,14,122,p);
            c.restore();
        }
    }
}

package com.baselghanem.driveos;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONObject;

/** Isolated, read-only preview; does not start a pairing, location, or network session. */
public final class VehiclePreviewActivity extends Activity {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Button[] controls=new Button[VehiclePreviewFrames.Mode.values().length];
    private DriveDashboard dashboard;
    private CarSettingsView settings;
    private PreviewSurface surface;
    private Typeface font;
    private int frame;
    private String eta,delayedEta;
    private VehiclePreviewFrames.Mode mode=VehiclePreviewFrames.Mode.HOME;
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(isFinishing()||dashboard==null||mode==VehiclePreviewFrames.Mode.SETTINGS)return;
            showFrame();
            if(mode==VehiclePreviewFrames.Mode.NAV)frame++;
            ui.postDelayed(this,mode==VehiclePreviewFrames.Mode.NAV?4200:2500);
        }
    };
    static void open(Activity activity){activity.startActivity(new Intent(activity,VehiclePreviewActivity.class));}

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        try{font=Typeface.createFromAsset(getAssets(),"Almarai-Regular.ttf");}catch(RuntimeException ignored){font=Typeface.DEFAULT;}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff061218);
        root.setPadding(dp(6),dp(2),dp(6),dp(3));
        LinearLayout toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button back=action("رجوع");back.setOnClickListener(v->finish());
        toolbar.addView(back,new LinearLayout.LayoutParams(-2,dp(41)));
        TextView badge=new TextView(this);badge.setTypeface(font,Typeface.BOLD);badge.setTextSize(14);
        badge.setTextColor(0xffb7e9e3);badge.setGravity(Gravity.CENTER);
        badge.setText("معاينة السيارة  •  بيانات تجريبية  •  "+VehiclePreviewFrames.CAR_VERSION);
        toolbar.addView(badge,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(toolbar,new LinearLayout.LayoutParams(-1,-2));
        surface=new PreviewSurface(this);
        root.addView(surface,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout switcher=new LinearLayout(this);switcher.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String[] labels={"الرئيسية","الملاحة","سكينة","الاعدادات"};
        VehiclePreviewFrames.Mode[] modes=VehiclePreviewFrames.Mode.values();
        for(int i=0;i<labels.length;i++){
            VehiclePreviewFrames.Mode target=modes[i];
            Button b=controls[i]=action(labels[i]);b.setOnClickListener(v->select(target));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),1);lp.setMarginStart(dp(3));lp.setMarginEnd(dp(3));
            switcher.addView(b,lp);
        }
        root.addView(switcher,new LinearLayout.LayoutParams(-1,-2));
        dashboard=new DriveDashboard(this,()->select(VehiclePreviewFrames.Mode.SETTINGS),
            ignored->select(VehiclePreviewFrames.Mode.NAV),()->select(VehiclePreviewFrames.Mode.HOME),()->select(VehiclePreviewFrames.Mode.NAV));
        Configuration shape=new Configuration(getResources().getConfiguration());
        shape.screenWidthDp=VehiclePreviewFrames.WIDTH_DP;shape.screenHeightDp=VehiclePreviewFrames.HEIGHT_DP;
        shape.orientation=Configuration.ORIENTATION_LANDSCAPE;
        settings=new CarSettingsView(createConfigurationContext(shape),this::notice,
            ()->select(VehiclePreviewFrames.Mode.SETTINGS),this::finish,true);
        settings.connection(true,true);
        settings.message("معاينة فقط. ما في اتصال فعلي بالسيارة.");
        settings.back.setOnClickListener(v->select(VehiclePreviewFrames.Mode.HOME));
        settings.qrButton.setOnClickListener(v->notice());
        settings.reconnect.setOnClickListener(v->notice());
        settings.stop.setOnClickListener(v->notice());
        settings.update.setOnClickListener(v->notice());
        settings.shareDiagnostics.setOnClickListener(v->notice());
        setContentView(root);
        VehiclePreviewFrames.Mode first=VehiclePreviewFrames.Mode.HOME;
        if(state!=null){
            try{first=VehiclePreviewFrames.Mode.valueOf(state.getString("scene","HOME"));}catch(IllegalArgumentException ignored){}
        }
        select(first);
    }
    @Override protected void onResume(){super.onResume();ui.removeCallbacks(tick);ui.post(tick);}
    @Override protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
    @Override protected void onSaveInstanceState(Bundle out){out.putString("scene",mode.name());super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){
        ui.removeCallbacks(tick);if(dashboard!=null){dashboard.close();dashboard=null;}super.onDestroy();
    }
    private void select(VehiclePreviewFrames.Mode target){
        mode=target;frame=0;
        SimpleDateFormat clock=new SimpleDateFormat("HH:mm",Locale.US);
        long now=System.currentTimeMillis();
        eta=clock.format(new Date(now+8*60_000));delayedEta=clock.format(new Date(now+10*60_000));
        ui.removeCallbacks(tick);
        for(int i=0;i<controls.length;i++){
            boolean active=i==mode.ordinal();
            controls[i].setSelected(active);
            controls[i].setTextColor(active?0xff092521:0xfff1faf8);
            controls[i].setBackgroundColor(active?0xff97e4d4:0xff172f39);
        }
        if(mode==VehiclePreviewFrames.Mode.SETTINGS){
            surface.show(settings.root);
            settings.openPairing();
        }else{
            surface.show(dashboard.view());
            dashboard.clearTrip();
            showFrame();ui.postDelayed(tick,mode==VehiclePreviewFrames.Mode.NAV?4200:2500);
        }
    }
    private void showFrame(){
        boolean route=VehiclePreviewFrames.route(mode);
        JSONObject data=new JSONObject();
        try{
            data.put("battery",83);data.put("navAccess",true);data.put("ageSeconds",0);
            data.put("speedKmh",VehiclePreviewFrames.speed(mode,frame));data.put("navActive",route);
            data.put("destProtocol",true);data.put("hasHome",true);data.put("hasWork",true);
            if(route){
                data.put("navTitle",VehiclePreviewFrames.navTitle(frame));data.put("navDetail",VehiclePreviewFrames.navDetail(frame,frame>=4?delayedEta:eta));
            }
        }catch(org.json.JSONException invalid){throw new IllegalStateException(invalid);}
        dashboard.data(data);
        if(route)dashboard.previewContext(PrayerScene.ASR,"العصر","15:21","باقي 24 د · مثال",false);
        else if(mode==VehiclePreviewFrames.Mode.SAKINAH)dashboard.previewContext(PrayerScene.ISHA,"العشاء","18:48","باقي 33 د · مثال",true);
        else dashboard.previewContext(PrayerScene.MAGHRIB,"المغرب","17:36","باقي 18 د · مثال",false);
    }
    private void notice(){Toast.makeText(this,"معاينة فقط، ما تغير شي بالربط او الاعدادات.",Toast.LENGTH_SHORT).show();}
    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    private Button action(String text){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);
        b.setTextColor(0xffedf8f7);b.setTypeface(font,Typeface.BOLD);b.setBackgroundColor(0xff172f39);
        b.setMinHeight(0);b.setMinWidth(0);b.setPadding(dp(5),0,dp(5),0);return b;
    }

    /** Give the native car view its normal design canvas, then proportionally fit it on a phone. */
    private final class PreviewSurface extends ViewGroup {
        private final int virtualWidth,virtualHeight;
        PreviewSurface(Activity a){
            super(a);virtualWidth=dp(VehiclePreviewFrames.WIDTH_DP);virtualHeight=dp(VehiclePreviewFrames.HEIGHT_DP);
            setClipChildren(true);setBackgroundColor(0xff061218);
        }
        void show(View view){
            if(getChildCount()==1&&getChildAt(0)==view)return;
            removeAllViews();addView(view,new ViewGroup.LayoutParams(virtualWidth,virtualHeight));
        }
        @Override protected void onMeasure(int width,int height){
            setMeasuredDimension(View.MeasureSpec.getSize(width),View.MeasureSpec.getSize(height));
            if(getChildCount()>0)getChildAt(0).measure(
                View.MeasureSpec.makeMeasureSpec(virtualWidth,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(virtualHeight,View.MeasureSpec.EXACTLY));
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            if(getChildCount()==0)return;
            View s=getChildAt(0);
            float zoom=Math.min((r-l)/(float)virtualWidth,(b-t)/(float)virtualHeight);
            int x=Math.round((r-l-virtualWidth*zoom)/2),y=Math.round((b-t-virtualHeight*zoom)/2);
            s.layout(x,y,x+virtualWidth,y+virtualHeight);s.setPivotX(0);s.setPivotY(0);s.setScaleX(zoom);s.setScaleY(zoom);
        }
    }
}

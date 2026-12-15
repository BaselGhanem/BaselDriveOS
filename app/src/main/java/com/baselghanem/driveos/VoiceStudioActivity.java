package com.baselghanem.driveos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;

/** Companion-only, visible activity. Recording never runs in the background. */
public final class VoiceStudioActivity extends Activity {
    private static final int MIC=51;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private VoiceGuide library;
    private LinearLayout body;
    private TextView banner;
    private Switch voiceSwitch;
    private MediaRecorder recorder;
    private MediaPlayer preview;
    private File temporary;
    private VoiceSlot recording,pending;
    private long started;
    private final Runnable end=()->stop(true);

    static void open(Activity a){a.startActivity(new Intent(a,VoiceStudioActivity.class));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(BuildConfig.IS_CAR){finish();return;}
        library=new VoiceGuide(this);
        ScrollView scroller=new ScrollView(this);scroller.setFillViewport(true);
        scroller.setBackgroundColor(0xff07171a);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        body.setPadding(dp(18),dp(22),dp(18),dp(28));scroller.addView(body);
        setContentView(scroller);
        render("");
    }

    private void render(String message){
        body.removeAllViews();
        TextView title=label("الملاحة بصوتي",26,0xffeff9f8);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        body.addView(title);
        body.addView(label("سجل كل عبارة لحالها لمدة تصل لـ5 ثوان. سجل المسافة وحدها، والتطبيق بيركبها قبل الاتجاه. التسجيلات تنحفظ على تلفونك وبتوصل تلقائيا للشاشة المربوطة، من دون رفع على الانترنت.",15,0xffa2bebf));
        voiceSwitch=new Switch(this);
        voiceSwitch.setText("تشغيل توجيه Basel Drive");
        voiceSwitch.setTextColor(Color.WHITE);
        voiceSwitch.setChecked(library.enabled());
        voiceSwitch.setOnCheckedChangeListener((b,checked)->library.setEnabled(checked));
        body.addView(voiceSwitch,new LinearLayout.LayoutParams(-1,dp(52)));
        banner=label(message.isEmpty()?"سجل وانت واقف. اذا ما في تسجيل، منستخدم صوت عربي محلي اذا متوفر على الشاشة.":message,14,0xff65dfd1);
        body.addView(banner);
        addSlot(VoiceSlot.TRIP_START);
        addSlot(VoiceSlot.TRIP_ARRIVAL);
        body.addView(label("صوت الوصول بيشتغل لما الخرائط تبعت اشارة وصول مؤكدة، مش لما يخلص العداد.",14,0xffa2bebf));
        for(VoiceSlot d:VoiceSlot.values())if(d!=VoiceSlot.TRIP_START&&d!=VoiceSlot.TRIP_ARRIVAL)addSlot(d);
    }

    private void addSlot(VoiceSlot d){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xff112b2e);panel.setPadding(dp(12),dp(8),dp(12),dp(4));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(8);body.addView(panel,pp);
        boolean exists=library.has(d);
        panel.addView(label(d.label()+(exists?"  ·  مسجل":""),16,0xffeff9f8));
        LinearLayout row=new LinearLayout(this);panel.addView(row);
        Button record=button(recording==d?"وقف واحفظ":exists?"سجل من جديد":"سجل");
        row.addView(record,new LinearLayout.LayoutParams(0,dp(52),1));
        record.setEnabled(recording==null||recording==d);
        record.setOnClickListener(v->{if(recording==d)stop(true);else request(d);});
        if(exists&&recording==null){
            Button play=button("اسمع");row.addView(play,new LinearLayout.LayoutParams(0,dp(52),1));
            play.setOnClickListener(v->preview(d));
            Button remove=button("حذف");row.addView(remove,new LinearLayout.LayoutParams(0,dp(52),1));
            remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("حذف التسجيل؟").setMessage(d.label())
                .setNegativeButton("الغاء",null).setPositiveButton("حذف",(dialog,i)->{releasePreview();library.remove(d);render("انحذف التسجيل. بيتحدث على الشاشة عند الاتصال.");}).show());
        }
    }

    private void request(VoiceSlot d){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            pending=d;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;
        }
        record(d);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=MIC)return;
        VoiceSlot d=pending;pending=null;
        if(d!=null&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)record(d);
        else banner.setText("سماح الميكروفون مطلوب للتسجيل بس.");
    }
    @SuppressWarnings("deprecation")
    private void record(VoiceSlot d){
        if(recorder!=null||isFinishing())return;
        releasePreview();
        try{
            temporary=File.createTempFile("voice-", ".m4a",getCacheDir());
            recorder=new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioChannels(1);
            recorder.setAudioSamplingRate(16000);
            recorder.setAudioEncodingBitRate(24000);
            recorder.setOutputFile(temporary.getAbsolutePath());
            recorder.setOnErrorListener((r,what,extra)->{if(r==recorder)stop(false);});
            recorder.prepare();recorder.start();
            recording=d;started=SystemClock.elapsedRealtime();
            render("عم نسجل: "+d.label());
            handler.postDelayed(end,5000);
        }catch(Exception ex){stop(false);render("ما قدرنا نبلش التسجيل. تأكد ان الميكروفون مش مستخدم بتطبيق تاني.");}
    }

    private void stop(boolean save){
        handler.removeCallbacks(end);
        VoiceSlot d=recording;recording=null;
        MediaRecorder r=recorder;recorder=null;
        if(r==null){if(temporary!=null){temporary.delete();temporary=null;}return;}
        boolean ok=false;
        try{r.stop();ok=true;}catch(RuntimeException ignored){}finally{r.release();}
        String message="";
        if(save&&ok&&d!=null&&SystemClock.elapsedRealtime()-started>=450){
            try{
                library.save(d,VoiceGuide.read(temporary));
                message="انحفظ التسجيل وبيتزامن وقت تتصل الشاشة.";
            }catch(Exception ignored){message="ما انحفظ التسجيل. جرب عبارة اقصر.";}
        }else if(save){message="التسجيل كتير قصير، جرب مرة تانية.";}
        if(temporary!=null){temporary.delete();temporary=null;}
        if(save&&!isFinishing())render(message);
    }
    private void preview(VoiceSlot d){
        releasePreview();
        try{
            preview=new MediaPlayer();
            preview.setDataSource(library.file(d).getAbsolutePath());
            preview.setOnPreparedListener(p->{if(preview==p)p.start();});
            preview.setOnCompletionListener(p->{if(preview==p)releasePreview();});
            preview.setOnErrorListener((p,a,b)->{if(preview==p)releasePreview();return true;});
            preview.prepareAsync();
        }catch(Exception ex){releasePreview();banner.setText("ما قدرنا نشغل التسجيل.");}
    }
    private void releasePreview(){if(preview!=null){preview.release();preview=null;}}
    @Override protected void onStop(){stop(false);releasePreview();super.onStop();}
    @Override protected void onRestart(){super.onRestart();render("");}
    @Override protected void onDestroy(){stop(false);releasePreview();super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Button button(String text){Button b=new Button(this);b.setText(text);b.setAllCaps(false);return b;}
    private TextView label(String text,int size,int color){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.START);t.setPadding(0,dp(4),0,dp(5));return t;
    }
}

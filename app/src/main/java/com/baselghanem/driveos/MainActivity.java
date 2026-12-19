package com.baselghanem.driveos;

import android.app.Activity;
import android.os.Bundle;


import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.hardware.Camera;
import android.view.SurfaceView;
import android.view.SurfaceHolder;
import com.google.zxing.*;
import com.google.zxing.common.*;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.LinkProperties;
import android.net.LinkAddress;
import android.view.View;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.location.Location;
import android.location.LocationManager;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import javax.net.ssl.*;

public class MainActivity extends Activity {
    private static final int PORT=28473;
    private volatile SSLServerSocket listener;
    private volatile boolean closed;
    private TextView status;
    private EditText pair;
    private Button host, connect;
    private LinearLayout scanPanel;
    private Camera camera;
    private volatile boolean scanning;
    private volatile boolean working;
    private SurfaceView preview;
    private String pendingCode;
    private AppUpdater updater;
    private ReleaseNotesDialog releaseNotes;
    private final SpeedHold releaseNotesSpeed = new SpeedHold();
    private boolean releaseNotesActive, releaseNotesNav;
    private final Runnable releaseNotesRecheck = this::refreshReleaseNotes;
    private void refreshReleaseNotes() {
        if(releaseNotes==null)return;
        boolean safe=!BuildConfig.IS_CAR || (dashboard!=null && !dashboard.inNavigationPip()
            && ReleaseNotes.carSafe(linked,releaseNotesNav,releaseNotesSpeed.at(android.os.SystemClock.elapsedRealtime())));
        releaseNotes.update(releaseNotesActive,safe);
        View decor=getWindow().getDecorView();
        decor.removeCallbacks(releaseNotesRecheck);
        // Revoke the stationary approval when a packet becomes stale, even when no packet arrives.
        if(BuildConfig.IS_CAR&&releaseNotes.showing())decor.postDelayed(releaseNotesRecheck,250);
    }
    private DriveDashboard dashboard;
    private CompanionDashboard companion;
    private ScrollView setupView;
    private CarSettingsView carSettings;
    private FrameLayout carRoot;
    private boolean carSetupVisible;
    private volatile boolean linked;
    private volatile SSLSocket connection;
    private volatile boolean prepared, serverRunning;
    private final Object pairingLock=new Object();
    private volatile int pairEpoch;
    private final java.util.concurrent.atomic.AtomicReference<String> navPrompt=new java.util.concurrent.atomic.AtomicReference<>();
    private volatile long navPromptUntil;
    private long lastTap;
    private void requestPhoneNavigation(String slot){
        String command=FavoritePlaces.command(slot);
        if(!linked||command==null)return;
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-lastTap<3000&&lastTap!=0)return;
        lastTap=now;
        navPromptUntil=now+4800;
        navPrompt.set(command);
    }
    private final BroadcastReceiver syncStatus=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){phoneStatus();}
    };
    private boolean syncReceiverRegistered;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        releaseNotes=new ReleaseNotesDialog(this);
        if(BuildConfig.IS_CAR){applyCarImmersive();initCar();return;}
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24),dp(20),dp(24),dp(20));
        layout.setBackgroundColor(0xff0b1117);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        boolean wide=BuildConfig.IS_CAR && getResources().getConfiguration().screenWidthDp>=480;
        ScrollView scroll=new ScrollView(this);setupView=scroll; scroll.setFillViewport(true);scroll.setFitsSystemWindows(!BuildConfig.IS_CAR);scroll.addView(layout);setContentView(scroll);
        LinearLayout left=layout;
        if(wide){layout.setOrientation(LinearLayout.HORIZONTAL);left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);
          LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMarginEnd(dp(12));layout.addView(left,lp);}

        TextView label=label("BASEL  /  DRIVE OS",14,0xff65d9d1);label.setLetterSpacing(.13f);left.addView(label);
        left.addView(label(BuildConfig.IS_CAR?"اربط سيارتك":"اربط هاتفك",32,0xfff2f6fa));
        left.addView(label("Designed by Basel Ghanem",14,0xff9baeb9));
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(16),dp(18),dp(16));card.setBackground(shape(0xff17232c,20));
        LinearLayout.LayoutParams cp=wide?new LinearLayout.LayoutParams(0,-2,1.1f):new LinearLayout.LayoutParams(-1,-2);cp.topMargin=wide?0:dp(18);cp.bottomMargin=dp(12);layout.addView(card,cp);
        (wide?left:card).addView(label("01  /  الاتصال بالشبكة",19,0xff73ddd4));
        (wide?left:card).addView(label(BuildConfig.IS_CAR?"شبك الشاشة على نقطة اتصال هاتفك (Hotspot). خلي السيارة متوقفة.":"شغل نقطة الاتصال (Hotspot) على هاتفك، ووصل شاشة السيارة عليها.",17,0xffd8e5ed));
        card.addView(label("02  /  الاقتران الامن",19,0xff73ddd4));
        card.addView(label(BuildConfig.IS_CAR?"اضغط عرض رمز QR، ثم افتح Companion على هاتفك وامسح الرمز بكاميرا الهاتف.":"تمسح QR مرة وحدة. بعدين، شغل الـHotspot وافتح التطبيق وبيحاول يتصل بالشاشة المحفوظة.",17,0xffd8e5ed));
        host=action("عرض رمز QR",true);card.addView(host);

        connect=action("مسح رمز السيارة",true);card.addView(connect);
        scanPanel=new LinearLayout(this);scanPanel.setOrientation(LinearLayout.VERTICAL);scanPanel.setVisibility(View.GONE);card.addView(scanPanel);
        preview=new SurfaceView(this);scanPanel.addView(preview,new LinearLayout.LayoutParams(-1,dp(240)));
        preview.getHolder().addCallback(new SurfaceHolder.Callback(){
          public void surfaceCreated(SurfaceHolder h){if(scanning)openCamera(h);}
          public void surfaceChanged(SurfaceHolder h,int f,int w,int t){}
          public void surfaceDestroyed(SurfaceHolder h){releaseCamera();}
        });
        pair=new EditText(this);pair.setVisibility(View.GONE);
        status=label("بانتظار بدء الاقتران",17,0xffeffaf9);status.setTextIsSelectable(false);status.setPadding(dp(12),dp(12),dp(12),dp(12));status.setBackground(shape(0xff22343d,12));card.addView(status);
        (wide?left:card).addView(label("03  /  نتيجة الاتصال",19,0xff73ddd4));
        (wide?left:card).addView(label("عند نجاح الاختبار تظهر بطارية الهاتف والموقع اذا سمحت بمشاركته.",16,0xffb9cbd5));
        Button stop=action("انهاء الجلسة",false);left.addView(stop);
        Button back=action("العودة للوحة القيادة",false);left.addView(back);back.setOnClickListener(v->showHome());
        host.setVisibility(BuildConfig.IS_CAR ? View.VISIBLE : View.GONE);
        connect.setVisibility(BuildConfig.IS_CAR ? View.GONE : View.VISIBLE);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button diagnostics=action("تشخيص الجهاز",false);left.addView(diagnostics);
        diagnostics.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("تشخيص الجهاز")
          .setMessage(Diagnostics.report(this)).setPositiveButton("اغلاق",null)
          .setNeutralButton("مشاركة التقرير",(d,w)->startActivity(Diagnostics.shareIntent(this))).show());
        if(!BuildConfig.IS_CAR){
          Button permission=action("السماح بمشاركة الموقع (اختياري)",false);left.addView(permission);
          permission.setOnClickListener(v->requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},21));
          android.content.SharedPreferences prefs=getSharedPreferences("drive_options",0);
          Switch apps=new Switch(this);apps.setText("مشاركة اسماء تطبيقات الهاتف");apps.setPadding(0,dp(12),0,dp(12));apps.setChecked(prefs.getBoolean("share_apps",false));left.addView(apps);
          apps.setOnCheckedChangeListener((button,checked)->prefs.edit().putBoolean("share_apps",checked).apply());
          Button nav=action("مزامنة ارشادات خرائط Google",false);left.addView(nav);
          nav.setOnClickListener(v->mapsAccess());
        }
        updater=new AppUpdater(this);
        Button update=action("فحص التحديثات  •  "+BuildConfig.VERSION_NAME,false);left.addView(update);update.setOnClickListener(v->updater.resumeInstall());
        updater.check(false);
        host.setOnClickListener(v->{
          if(serverRunning){
            clearCarPairing();try{if(connection!=null)connection.close();if(listener!=null)listener.close();}catch(IOException ignored){}
            host.setEnabled(false);getWindow().getDecorView().postDelayed(this::startServer,700);
          }else{clearCarPairing();startServer();}
        });
        connect.setOnClickListener(v->{
            if(CompanionSync.remembered(this)!=null){
                new android.app.AlertDialog.Builder(this).setTitle("تغيير السيارة المرتبطة؟")
                    .setMessage("ما بتحتاج تمسح الرمز مرة ثانية لنفس الشاشة. المسح فقط لاقتران جديد.")
                    .setNegativeButton("الغاء",null).setPositiveButton("مسح رمز جديد",(d,w)->scanWithPermission()).show();
            }else scanWithPermission();
        });
        Button forget=action("نسيان اقتران السيارة",false);left.addView(forget);
        forget.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("نسيان السيارة؟")
            .setMessage("بينحذف الاقتران من الهاتف وبتحتاج تمسح QR مرة واحدة اذا رجعت بدك تربطها.")
            .setNegativeButton("الغاء",null).setPositiveButton("نسيان",(d,w)->{CompanionSync.unpair(this);showHome();phoneStatus();}).show());
        stop.setText("ايقاف المزامنة مؤقتا");stop.setOnClickListener(v->{togglePhoneSync();showHome();});
        companion=new CompanionDashboard(this,()->{setContentView(setupView);},()->requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},21),()->diagnostics.performClick(),()->updater.resumeInstall(),this::togglePhoneSync,this::mapsAccess,()->PhoneDestinations.settings(this));
        setContentView(companion.view());
        phoneStatus();
    }
    private void initCar(){
        updater=new AppUpdater(this);
        carSettings=new CarSettingsView(this,this::openWifi,()->{carSettings.openPairing();showSetup();},this::finish);
        setupView=carSettings.root;
        host=carSettings.qrButton;status=carSettings.status;
        host.setOnClickListener(v->{
            if(linked||carPrefs().contains("token")){
                new android.app.AlertDialog.Builder(this).setTitle("اقتران جديد؟")
                    .setMessage("هالخطوة بتلغي ربط الهاتف الحالي. اذا الاتصال بس انقطع، جرب ترجع على نفس الـHotspot اول.")
                    .setNegativeButton("الغاء",null).setPositiveButton("اعرض رمز جديد",(dialog,which)->restartPairing()).show();
            }else restartPairing();
        });
        carSettings.reconnect.setOnClickListener(v->{if(!serverRunning)startServer();else show("افتح Companion على الهاتف وتأكد ان الشاشة على نفس شبكة الـHotspot.");});
        carSettings.back.setOnClickListener(v->showHome());
        carSettings.stop.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("قطع الربط")
            .setMessage("للاستخدام من جديد، لازم تربط الهاتف بشاشة السيارة.")
            .setNegativeButton("الغاء",null).setPositiveButton("قطع الربط",(dialog,which)->{disconnect();showHome();}).show());
        carSettings.shareDiagnostics.setOnClickListener(v->startActivity(Diagnostics.shareIntent(this)));
        carSettings.update.setOnClickListener(v->updater.resumeInstall());
        dashboard=new DriveDashboard(this,this::showSetup,()->Toast.makeText(this,"شغل الملاحة في خرائط Google على الهاتف لتصل الارشادات الى الشاشة",Toast.LENGTH_LONG).show(),this::requestPhoneNavigation);
        carSettings.tripVoiceMute.setChecked(dashboard.tripVoiceMuted());
        carSettings.tripVoiceMute.setOnCheckedChangeListener((button,muted)->dashboard.setTripVoiceMuted(muted));
        dashboard.onTripVoiceChanged(()->carSettings.tripVoiceMute.setChecked(dashboard.tripVoiceMuted()));
        carRoot=new FrameLayout(this);
        carRoot.addView(dashboard.view(),new FrameLayout.LayoutParams(-1,-1));
        carRoot.addView(carSettings.gate,new FrameLayout.LayoutParams(-1,-1));
        dashboard.offline("بانتظار الاقتران");
        showDash();
        updater.check(false);
        if(carPrefs().contains("token"))startServer();
    }
    private void openWifi(){
        try{startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));}
        catch(ActivityNotFoundException e){show("افتح اعدادات Wi-Fi من نظام الشاشة ووصلها على شبكة الهاتف.");}
    }
    private void restartPairing(){
        clearCarPairing();disconnected();
        carSettings.code(null,0);host.setEnabled(false);
        try{if(connection!=null)connection.close();if(listener!=null)listener.close();}catch(IOException ignored){}
        startServer();
    }
    private void mapsAccess(){
          android.content.SharedPreferences prefs=getSharedPreferences("drive_options",0);
              boolean on=prefs.getBoolean("maps_navigation",false);
              new android.app.AlertDialog.Builder(this).setTitle("ارشادات خرائط Google")
                .setMessage("بعد اذنك، يعرض Basel Drive نص اشعار الملاحة الجاري من خرائط Google فقط داخل الاتصال المشفر مع سيارتك. لا يرسل الاشعارات الاخرى ولا يحفظ سجل الملاحة.")
                .setPositiveButton("فتح اعدادات الوصول",(d,w)->{
                    prefs.edit().putBoolean("maps_navigation",true).apply();
                    try{startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}
                    catch(ActivityNotFoundException ignored){show("اعدادات وصول الاشعارات غير متاحة");}
                }).setNegativeButton(on?"ايقاف المزامنة":"الغاء",(d,w)->{if(on)prefs.edit().putBoolean("maps_navigation",false).apply();}).show();
    }
    private void showHome(){
        if(BuildConfig.IS_CAR){showDash();return;}
        releaseCamera();scanning=false;scanPanel.setVisibility(View.GONE);connect.setEnabled(true);
        if(companion.view().getParent()==null)setContentView(companion.view());
    }
    @Override public void onBackPressed(){
        if(BuildConfig.IS_CAR){
            if(carSetupVisible){showDash();return;}
            if(linked&&dashboard!=null&&dashboard.closeSakinah())return;
            // The popup blocks the application, not Android's exit/back controls.
            super.onBackPressed();return;
        }
        if(setupView.getParent()!=null){showHome();return;}super.onBackPressed();
    }
    private void showSetup(){
        if(!BuildConfig.IS_CAR||isFinishing())return;
        carSetupVisible=true;setContentView(setupView);refreshCarGate();
        if(!carPrefs().contains("token")&&!serverRunning&&!carSettings.qr.hasCode()&&carSettings.pairingSelected())startServer();
        setupView.post(()->CockpitMotion.enter(setupView,8,0));
    }
    private void showDash(){
        if(carRoot==null||isFinishing())return;
        carSetupVisible=false;
        if(carRoot.getParent()==null)setContentView(carRoot);
        refreshCarGate();
    }
    private void refreshCarGate(){
        if(carSettings==null||dashboard==null||closed)return;
        boolean pip=dashboard.inNavigationPip();
        CarLinkGate.Screen view=CarLinkGate.screen(linked,carSetupVisible,pip);
        boolean blocked=view==CarLinkGate.Screen.LINK_POPUP;
        carSettings.gate.setVisibility(blocked?View.VISIBLE:View.GONE);
        dashboard.view().setVisibility(blocked?View.INVISIBLE:View.VISIBLE);
        dashboard.view().setImportantForAccessibility(blocked?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        carSettings.connection(linked,carPrefs().contains("token"));
    }
    private void receive(JSONObject d,int epoch){
        synchronized(pairingLock){
            if(closed||epoch!=pairEpoch)return;
            linked=true;
        }
        runOnUiThread(()->{
            if(closed||dashboard==null||epoch!=pairEpoch||!linked)return;
            dashboard.data(d);
            releaseNotesSpeed.packet(d.optDouble("speedKmh",Double.NaN),
                d.optLong("ageSeconds",Long.MAX_VALUE),android.os.SystemClock.elapsedRealtime());
            releaseNotesNav=d.optBoolean("navActive",true);
            refreshReleaseNotes();
            if(carSetupVisible&&carSettings.pairingSelected()&&carSettings.qr.hasCode())showDash();
            else refreshCarGate();
        });
    }
    private void disconnected(){
        navPrompt.set(null);linked=false;
        runOnUiThread(()->{
            if(closed||dashboard==null||linked)return;
            releaseNotesSpeed.clear();refreshReleaseNotes();
            dashboard.offline("بانتظار الاتصال");dashboard.closeSakinah();
            if(carPrefs().contains("token"))carSettings.message("بانتظار رجوع اتصال Companion على نفس الشبكة.");
            refreshCarGate();
        });
    }
    private android.content.SharedPreferences carPrefs(){return getSharedPreferences("drive_car_pairing",0);}
    private void clearCarPairing(){
        if(dashboard!=null)dashboard.clearTrip();
        synchronized(pairingLock){
            pairEpoch++;
            linked=false;
            carPrefs().edit().remove("token").commit();
            new android.util.AtomicFile(new File(getNoBackupFilesDir(),"drive-identity")).delete();
            new VoiceGuide(this).clear();
        }
    }
    private void startServer(){
        if(closed)return;
        if(serverRunning){getWindow().getDecorView().postDelayed(this::startServer,250);return;}
        serverRunning=true;host.setEnabled(false);int epoch=pairEpoch;new Thread(()->serve(epoch),"drive-car-host").start();
    }
    private void disconnect(){
        linked=false;
        if(BuildConfig.IS_CAR){clearCarPairing();try{if(connection!=null)connection.close();if(listener!=null)listener.close();}catch(Exception ignored){}disconnected();}
        else CompanionSync.unpair(this);
        show("تم قطع الاتصال");
    }
    private void phoneStatus(){
        linked=CompanionSync.linked;
        if(companion!=null)companion.status(CompanionSync.status,linked);
        if(linked && setupView.getParent()!=null && !scanning && prepared){prepared=false;showHome();}
    }
    private void resumePhone(){
        if(CompanionSync.remembered(this)!=null&&!CompanionSync.paused(this))beginPhone(null);
    }
    private void scanWithPermission(){
        if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.CAMERA},22);
        else startScanner();
    }
    private void togglePhoneSync(){
        if(CompanionSync.remembered(this)==null){setContentView(setupView);return;}
        if(CompanionSync.paused(this)){try{CompanionSync.resume(this);show("جار الاتصال بالسيارة المحفوظة");}
            catch(RuntimeException e){show("تعذر بدء المزامنة. حاول مرة ثانية.");}}
        else{CompanionSync.pause(this);show("المزامنة متوقفة مؤقتا • الاقتران محفوظ");}
    }
    private void beginPhone(String code){
        try{CompanionSync.start(this,code);}catch(RuntimeException e){show("تعذر بدء المزامنة، افتح التطبيق وحاول مرة ثانية");}
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView label(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(TypedValue.COMPLEX_UNIT_SP,size);t.setTextColor(color);t.setPadding(0,dp(5),0,dp(6));if(size>=19)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button action(String value,boolean primary){Button b=new Button(this);b.setText(value);b.setTextColor(0xfff4fbfa);b.setTextSize(17);b.setAllCaps(false);b.setMinHeight(dp(52));b.setBackground(shape(primary?0xff087e80:0xff263640,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(9);b.setLayoutParams(p);return b;}
    private void show(String s){runOnUiThread(()->{if(!closed){if(carSettings!=null)carSettings.message(s);else status.setText(s);if(companion!=null)companion.status(s,linked);}});}
    private static String hex(byte[] b){StringBuilder s=new StringBuilder(); for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
    static String pin(X509Certificate c)throws Exception{return hex(MessageDigest.getInstance("SHA-256").digest(c.getEncoded()));}
    private String ip()throws Exception{
        ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        if(cm!=null)for(Network net:cm.getAllNetworks()){
          NetworkCapabilities cap=cm.getNetworkCapabilities(net);
          LinkProperties lp=cm.getLinkProperties(net);
          if(cap!=null&&lp!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            for(LinkAddress a:lp.getLinkAddresses())if(a.getAddress() instanceof Inet4Address&&a.getAddress().isSiteLocalAddress())return a.getAddress().getHostAddress();
        }
        for(NetworkInterface n:Collections.list(NetworkInterface.getNetworkInterfaces()))
          if(n.isUp()&&!n.isLoopback())for(InetAddress a:Collections.list(n.getInetAddresses()))
            if(a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
        throw new IOException("No local IPv4 address");
    }
    private void serve(int epoch){
      DatagramSocket discovery=null;
      try{
        show("جاري تجهيز اتصال مشفر...");
        String token;
        boolean paired;
        SessionIdentity identity;
        synchronized(pairingLock){
          if(epoch!=pairEpoch||closed)return;
          File keyFile=new File(getNoBackupFilesDir(),"drive-identity");
          token=carPrefs().getString("token",null);
          paired=token!=null&&keyFile.isFile();
          if(!paired){byte[] secret=new byte[16];new SecureRandom().nextBytes(secret);token=hex(secret);}
          identity=SessionIdentity.open(keyFile,paired);
        }
        SSLContext ctx=SSLContext.getInstance("TLS");ctx.init(identity.managers,null,new SecureRandom());
        String address=paired?null:ip();
        listener=(SSLServerSocket)ctx.getServerSocketFactory().createServerSocket(PORT,4);
        listener.setEnabledProtocols(new String[]{"TLSv1.2"});listener.setSoTimeout(120000);
        if(closed||epoch!=pairEpoch){listener.close();return;}
        long expire=android.os.SystemClock.elapsedRealtime()+120000;
        if(!paired){
          String code=address+":"+pin(identity.certificate)+":"+token;
          showQr(code,epoch,expire);show("امسح الرمز من هاتفك خلال دقيقتين");
        }else{show("بانتظار اتصال الهاتف تلقائيا");}
        try{discovery=PairDiscovery.responder(()->!closed&&epoch==pairEpoch?carPrefs().getString("token",null):null);}
        catch(IOException ignored){/* Saved IPv4 over TLS still works. */}
        runOnUiThread(()->{if(!closed&&epoch==pairEpoch)host.setEnabled(true);});
        while(!closed&&epoch==pairEpoch&&!listener.isClosed()&&(paired||android.os.SystemClock.elapsedRealtime()<expire)){
          listener.setSoTimeout(paired?15000:Math.max(1000,(int)(expire-android.os.SystemClock.elapsedRealtime())));
          try(SSLSocket s=(SSLSocket)listener.accept()){
            if(!PairDiscovery.local(s.getInetAddress()))continue;
            connection=s;s.setSoTimeout(10000);s.startHandshake();
            DataInputStream in=new DataInputStream(s.getInputStream());DataOutputStream out=new DataOutputStream(s.getOutputStream());
            byte[] expected=("PING:"+token).getBytes("UTF-8"), actual=new byte[expected.length];in.readFully(actual);
            if(!MessageDigest.isEqual(expected,actual))throw new SecurityException("Invalid pairing");
            if(!paired){
              synchronized(pairingLock){
                if(epoch!=pairEpoch||closed)break;
                if(!carPrefs().edit().putString("token",token).commit())throw new IOException("Could not save pairing");
                paired=true;
              }
            }
            out.writeUTF("OK");out.flush();
            VoiceGuide voices=new VoiceGuide(this);
            while(!closed&&epoch==pairEpoch&&!s.isClosed()){
              JSONObject data=new JSONObject(in.readUTF());if(!"PONG".equals(data.optString("type")))throw new IOException("Invalid response");
              String voiceReply;
              synchronized(pairingLock){
                if(closed||epoch!=pairEpoch)break;
                voiceReply=voices.acceptSnapshot(data);
              }
              data.remove("voiceClip");data.remove("voiceSlot");
              receive(data,epoch);show("متصل بهاتفك");
              runOnUiThread(()->{if(!closed&&epoch==pairEpoch&&carSettings.qr.hasCode())carSettings.code(null,0);});
              String cmd=navPrompt.getAndSet(null);
              boolean eligible=cmd!=null&&data.optBoolean("destProtocol")&&data.optBoolean("navAccess")&&
                  !data.optBoolean("navActive")&&android.os.SystemClock.elapsedRealtime()<=navPromptUntil&&
                  FavoritePlaces.available(data,FavoritePlaces.slot(cmd));
              out.writeUTF(eligible?cmd:voiceReply);out.flush();
            }
          }catch(java.net.SocketTimeoutException e){if(!paired)break;}catch(Exception e){if(!paired&&android.os.SystemClock.elapsedRealtime()>=expire)break;}
          finally{connection=null;disconnected();}
        }
      }catch(Exception e){show("تعذر تجهيز الاقتران: "+e.getClass().getSimpleName()+" - "+(e.getMessage()==null?"":e.getMessage()));}
      finally{
        if(discovery!=null)discovery.close();
        synchronized(pairingLock){
          if(epoch==pairEpoch&&!carPrefs().contains("token"))
              new android.util.AtomicFile(new File(getNoBackupFilesDir(),"drive-identity")).delete();
        }
        try{if(listener!=null)listener.close();}catch(Exception ignored){}
        serverRunning=false;
        runOnUiThread(()->{if(!closed&&epoch==pairEpoch){
          boolean expired=carSettings.qr.hasCode();
          host.setEnabled(true);carSettings.code(null,0);
          if(expired&&!carPrefs().contains("token"))carSettings.message("انتهت صلاحية الرمز. اضغط عرض الرمز لتجديده.");
          if(carPrefs().contains("token"))getWindow().getDecorView().postDelayed(()->{if(!serverRunning&&carPrefs().contains("token"))startServer();},3000);
        }});
      }
    }
    private void showQr(String code,int epoch,long expires)throws Exception{
      BitMatrix matrix=PairQrGrid.encode(code);
      runOnUiThread(()->{if(!closed&&epoch==pairEpoch&&!linked)carSettings.code(matrix,expires);});
    }
    private void startScanner(){scanning=true;connect.setEnabled(false);scanPanel.setVisibility(View.VISIBLE);show("وجه كاميرا الهاتف نحو رمز QR على شاشة السيارة");if(preview.getHolder().getSurface().isValid())openCamera(preview.getHolder());}
    private void openCamera(SurfaceHolder holder){
      if(camera!=null||!scanning)return;
      try{camera=Camera.open();Camera.Parameters params=camera.getParameters();if(params.getSupportedFocusModes()!=null&&params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);params.setPreviewFormat(android.graphics.ImageFormat.NV21);camera.setParameters(params);camera.setDisplayOrientation(90);camera.setPreviewDisplay(holder);camera.setPreviewCallback((bytes,cam)->{
        if(!scanning||working)return;
        Camera.Size size=cam.getParameters().getPreviewSize();
        try{PlanarYUVLuminanceSource source=new PlanarYUVLuminanceSource(bytes,size.width,size.height,0,0,size.width,size.height,false);
          String code=new com.google.zxing.qrcode.QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
          if(!code.matches("[0-9.]{7,15}:[0-9a-f]{64}:[0-9a-f]{32}"))return;
          working=true;scanning=false;runOnUiThread(()->{releaseCamera();scanPanel.setVisibility(View.GONE);
            new android.app.AlertDialog.Builder(this).setTitle("ربط السيارة").setMessage("هل تسمح بمشاركة بطارية الهاتف والموقع المصرح به مع السيارة التي مسحت رمزها؟")
              .setPositiveButton("اتصال",(d,w)->{working=false;prepared=true;beginPhone(code);connect.setEnabled(true);})
              .setNegativeButton("الغاء",(d,w)->{working=false;connect.setEnabled(true);show("تم الغاء الاقتران");}).setCancelable(false).show();});
        }catch(ReaderException ignored){}
      });camera.startPreview();}catch(Exception e){releaseCamera();scanning=false;connect.setEnabled(true);scanPanel.setVisibility(View.GONE);show("تعذر فتح كاميرا الهاتف");}
    }
    private void releaseCamera(){if(camera!=null){try{camera.setPreviewCallback(null);camera.stopPreview();camera.release();}catch(Exception ignored){}camera=null;}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==21)resumePhone();
        if(request==22){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startScanner();else show("يلزم السماح بالكاميرا لمسح رمز السيارة");}
    }
    @Override protected void onUserLeaveHint(){
        super.onUserLeaveHint();
        if(!BuildConfig.IS_CAR || android.os.Build.VERSION.SDK_INT<26 || dashboard==null || !CarLinkGate.permitsDashboard(linked,carSetupVisible,dashboard.inNavigationPip()) || !dashboard.canEnterNavigationPip() || !getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE))return;
        if(setupView.getParent()!=null)return;
        enterNavigationPip();
    }
    @android.annotation.TargetApi(26)
    private void enterNavigationPip(){
        if(isInPictureInPictureMode()||isFinishing())return;
        try{enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder().setAspectRatio(new android.util.Rational(16,9)).build());}
        catch(RuntimeException unsupported){ /* OEM firmware or Android settings declined PiP. */ }
    }
    @Override public void onPictureInPictureModeChanged(boolean inPip,android.content.res.Configuration config){
        super.onPictureInPictureModeChanged(inPip,config);
        if(!BuildConfig.IS_CAR||dashboard==null)return;
        dashboard.navigationPip(inPip);
        refreshReleaseNotes();
        if(!inPip)applyCarImmersive();
        refreshCarGate();
    }
    private void applyCarImmersive(){
        if(dashboard!=null&&dashboard.inNavigationPip())return;
        if(!BuildConfig.IS_CAR)return;
        if(android.os.Build.VERSION.SDK_INT>=30&&applyModernImmersive())return;
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @android.annotation.TargetApi(30)
    private boolean applyModernImmersive(){
        android.view.WindowInsetsController controls=getWindow().getInsetsController();
        if(controls==null)return false;
        controls.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        controls.hide(android.view.WindowInsets.Type.systemBars());
        return true;
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused)applyCarImmersive();
    }
    @Override protected void onResume(){
        super.onResume();
        releaseNotesActive=true;refreshReleaseNotes();
        if(BuildConfig.IS_CAR){applyCarImmersive();refreshCarGate();if(!serverRunning&&carPrefs().contains("token"))startServer();}
        if(!BuildConfig.IS_CAR){
            PhoneDestinations.visible(this);
            IntentFilter filter=new IntentFilter(CompanionSync.STATUS);
            if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(syncStatus,filter,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(syncStatus,filter);
            syncReceiverRegistered=true;phoneStatus();resumePhone();
        }
    }
    @Override protected void onPause(){
        releaseNotesActive=false;refreshReleaseNotes();
        if(dashboard!=null)dashboard.closeNewsArticle();
        if(!BuildConfig.IS_CAR)PhoneDestinations.hidden(this);
        super.onPause();releaseCamera();if(scanning){scanning=false;scanPanel.setVisibility(View.GONE);connect.setEnabled(true);}
        if(syncReceiverRegistered){unregisterReceiver(syncStatus);syncReceiverRegistered=false;}
    }
    @Override protected void onDestroy(){
        closed=true;if(dashboard!=null)dashboard.close();if(companion!=null)companion.close();releaseCamera();
        try{if(connection!=null)connection.close();if(listener!=null)listener.close();}catch(Exception ignored){}
        super.onDestroy();
    }
}

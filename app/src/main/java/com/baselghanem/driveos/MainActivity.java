package com.baselghanem.driveos;

import android.app.Activity;
import android.os.Bundle;


import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.graphics.Bitmap;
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
    private ImageView qr;
    private LinearLayout scanPanel;
    private Camera camera;
    private volatile boolean scanning;
    private volatile boolean working;
    private SurfaceView preview;
    private String pendingCode;
    private AppUpdater updater;
    private DriveDashboard dashboard;
    private CompanionDashboard companion;
    private ScrollView setupView;
    private volatile boolean active;
    private volatile boolean linked;
    private volatile boolean askMaps;
    private volatile SSLSocket connection;
    private volatile String rememberedCode;
    private volatile boolean clientRunning;
    private volatile Location liveLocation;
    private LocationManager liveManager;
    private final android.location.LocationListener liveListener=new android.location.LocationListener(){public void onLocationChanged(Location value){liveLocation=value;}public void onProviderEnabled(String p){}public void onProviderDisabled(String p){}public void onStatusChanged(String p,int s,Bundle b){}};

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if(BuildConfig.IS_CAR)getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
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
        card.addView(label(BuildConfig.IS_CAR?"اضغط عرض رمز QR، ثم افتح Companion على هاتفك وامسح الرمز بكاميرا الهاتف.":"على شاشة السيارة اضغط عرض رمز QR، ثم اضغط مسح الرمز هنا ووجه الكاميرا نحو الشاشة.",17,0xffd8e5ed));
        host=action("عرض رمز QR",true);card.addView(host);
        qr=new ImageView(this);qr.setAdjustViewBounds(true);qr.setVisibility(View.GONE);
        LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(dp(wide?160:210),dp(wide?160:210));qp.gravity=android.view.Gravity.CENTER_HORIZONTAL;card.addView(qr,qp);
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
        }
        updater=new AppUpdater(this);
        Button update=action("فحص التحديثات  •  "+BuildConfig.VERSION_NAME,false);left.addView(update);update.setOnClickListener(v->updater.resumeInstall());
        updater.check(false);
        host.setOnClickListener(v->{host.setEnabled(false); new Thread(this::serve).start();});
        connect.setOnClickListener(v->{if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.CAMERA},22);else startScanner();});
        stop.setOnClickListener(v->{disconnect();showHome();});
        if(BuildConfig.IS_CAR){
          dashboard=new DriveDashboard(this,()->showSetup(),()->updater.resumeInstall(),()->{if(linked){askMaps=true;Toast.makeText(this,"سيتم فتح الخرائط على الهاتف",Toast.LENGTH_SHORT).show();}else Toast.makeText(this,"اربط الهاتف اولا",Toast.LENGTH_SHORT).show();},()->disconnect());
          setContentView(dashboard.view());dashboard.offline("بانتظار الاقتران");
        }else{
          companion=new CompanionDashboard(this,()->{setContentView(setupView);},()->requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},21),()->diagnostics.performClick(),()->updater.resumeInstall(),()->disconnect());
          setContentView(companion.view());
          companion.status("بانتظار الاقتران",false);
        }
    }
    private void showHome(){releaseCamera();scanning=false;scanPanel.setVisibility(View.GONE);connect.setEnabled(true);View target=BuildConfig.IS_CAR?dashboard.view():companion.view();if(target.getParent()==null)setContentView(target);}
    @Override public void onBackPressed(){if(setupView.getParent()!=null){showHome();return;}super.onBackPressed();}
    private void showSetup(){if(BuildConfig.IS_CAR){setContentView(setupView);}}
    private void showDash(){if(dashboard!=null){if(dashboard.view().getParent()==null)setContentView(dashboard.view());}}
    private void receive(JSONObject d){linked=true;runOnUiThread(()->{if(!closed&&dashboard!=null){dashboard.data(d);showDash();}});}
    private void disconnected(){linked=false;runOnUiThread(()->{if(!closed&&dashboard!=null)dashboard.offline("بانتظار الاتصال");});}
    private void disconnect(){rememberedCode=null;linked=false;askMaps=false;try{if(connection!=null)connection.close();}catch(Exception ignored){}try{if(listener!=null)listener.close();}catch(Exception ignored){}disconnected();show("تم قطع الاتصال");}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView label(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(TypedValue.COMPLEX_UNIT_SP,size);t.setTextColor(color);t.setPadding(0,dp(5),0,dp(6));if(size>=19)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button action(String value,boolean primary){Button b=new Button(this);b.setText(value);b.setTextColor(0xfff4fbfa);b.setTextSize(17);b.setAllCaps(false);b.setMinHeight(dp(52));b.setBackground(shape(primary?0xff087e80:0xff263640,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(9);b.setLayoutParams(p);return b;}
    private void show(String s){runOnUiThread(()->{if(!closed){status.setText(s);if(companion!=null)companion.status(s,linked);}});}
    private static String hex(byte[] b){StringBuilder s=new StringBuilder(); for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
    private static String pin(X509Certificate c)throws Exception{return hex(MessageDigest.getInstance("SHA-256").digest(c.getEncoded()));}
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
    private void serve(){
      try{
        show("جاري تجهيز اتصال مشفر...");
        // This embedded head unit may not implement the hardware AndroidKeyStore.
        // A fresh in-memory RSA identity is pinned by the QR on every pairing.
        SessionIdentity identity=SessionIdentity.create();
        SSLContext ctx=SSLContext.getInstance("TLS");ctx.init(identity.managers,null,new SecureRandom());
        byte[] secret=new byte[16];new SecureRandom().nextBytes(secret);String token=hex(secret);
        String address=ip();
        listener=(SSLServerSocket)ctx.getServerSocketFactory().createServerSocket(PORT,4,InetAddress.getByName(address));
        listener.setEnabledProtocols(new String[]{"TLSv1.2"});listener.setSoTimeout(120000);
        if(closed){listener.close();return;}
        String code=address+":"+pin(identity.certificate)+":"+token;
        showQr(code);show("امسح الرمز من هاتفك خلال دقيقتين");
        boolean paired=false;
        long expire=android.os.SystemClock.elapsedRealtime()+120000;
        while(!closed&&!listener.isClosed()&&(paired||android.os.SystemClock.elapsedRealtime()<expire)){
          listener.setSoTimeout(paired?15000:Math.max(1000,(int)(expire-android.os.SystemClock.elapsedRealtime())));
          try(SSLSocket s=(SSLSocket)listener.accept()){
            connection=s;s.setSoTimeout(10000);s.startHandshake();
            DataInputStream in=new DataInputStream(s.getInputStream());DataOutputStream out=new DataOutputStream(s.getOutputStream());
            byte[] expected=("PING:"+token).getBytes("UTF-8"), actual=new byte[expected.length];in.readFully(actual);
            if(!MessageDigest.isEqual(expected,actual))throw new SecurityException("Invalid pairing");
            out.writeUTF("OK");out.flush();
            while(!closed&&!s.isClosed()){
              JSONObject data=new JSONObject(in.readUTF());if(!"PONG".equals(data.optString("type")))throw new IOException("Invalid response");
              paired=true;receive(data);show("✓ تم الاتصال المشفر");
              runOnUiThread(()->{qr.setImageDrawable(null);qr.setVisibility(View.GONE);});
              String command=askMaps?"MAPS":"DONE";askMaps=false;out.writeUTF(command);out.flush();
            }
          }catch(java.net.SocketTimeoutException e){if(!paired)break;}catch(Exception e){if(!paired&&android.os.SystemClock.elapsedRealtime()>=expire)break;}
          finally{connection=null;disconnected();}
        }
      }catch(Exception e){show("تعذر تجهيز الاقتران: "+e.getClass().getSimpleName()+" - "+(e.getMessage()==null?"":e.getMessage()));}
      finally{try{if(listener!=null)listener.close();}catch(Exception ignored){};runOnUiThread(()->{if(!closed){host.setEnabled(true);connect.setEnabled(true);qr.setImageDrawable(null);qr.setVisibility(View.GONE);}});}
    }
    private void probe(String code){
      if(clientRunning){rememberedCode=code;return;}clientRunning=true;
      try{
        String[] p=code.split(":");
        if(p.length!=3||!p[0].matches("[0-9.]{7,15}")||!p[1].matches("[0-9a-f]{64}")||!p[2].matches("[0-9a-f]{32}"))throw new IOException("Invalid code");
        InetAddress address=InetAddress.getByName(p[0]);if(!address.isSiteLocalAddress())throw new IOException("Local network only");
        SSLContext ctx=SSLContext.getInstance("TLS");
        ctx.init(null,new TrustManager[]{new X509TrustManager(){
          public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
          public void checkClientTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{throw new java.security.cert.CertificateException();}
          public void checkServerTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{
            try{if(c.length<1||!pin(c[0]).equals(p[1]))throw new SecurityException();}catch(Exception e){throw new java.security.cert.CertificateException("Pairing certificate mismatch",e);}
          }
        }},new SecureRandom());
        rememberedCode=code;
        while(!closed&&active&&code.equals(rememberedCode)){
          try(SSLSocket s=(SSLSocket)ctx.getSocketFactory().createSocket()){
            connection=s;s.setEnabledProtocols(new String[]{"TLSv1.2"});s.connect(new InetSocketAddress(address,PORT),7000);s.setSoTimeout(10000);s.startHandshake();
            DataOutputStream out=new DataOutputStream(s.getOutputStream());out.write(("PING:"+p[2]).getBytes("UTF-8"));out.flush();
            DataInputStream in=new DataInputStream(s.getInputStream());if(!"OK".equals(in.readUTF()))throw new SecurityException("Not authenticated");
            while(!closed&&active&&code.equals(rememberedCode)){
              out.writeUTF(snapshot().toString());out.flush();String ack=in.readUTF();
              if(!"DONE".equals(ack)&&!"MAPS".equals(ack))throw new IOException("No acknowledgement");
              linked=true;show("✓ اتصال مباشر • يتم تحديث بيانات الهاتف");runOnUiThread(()->{connect.setEnabled(true);if(setupView.getParent()!=null&&!scanning)showHome();});
              if("MAPS".equals(ack))runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0")).setPackage("com.google.android.apps.maps"));}catch(Exception e){show("خرائط Google غير متاحة على الهاتف");}});
              Thread.sleep(4000);
            }
          }catch(Exception e){linked=false;show("انقطع الاتصال • جار اعادة المحاولة");runOnUiThread(()->connect.setEnabled(true));if(active&&code.equals(rememberedCode))Thread.sleep(3000);}
          finally{connection=null;}
        }
      }catch(Exception e){rememberedCode=null;show("تعذر الاتصال: "+e.getClass().getSimpleName()+" - تحقق من الشبكة والرمز");}
      finally{clientRunning=false;runOnUiThread(()->{if(!closed){host.setEnabled(true);connect.setEnabled(true);qr.setImageDrawable(null);qr.setVisibility(View.GONE);if(active&&!scanning&&rememberedCode!=null){final String next=rememberedCode;new Thread(()->probe(next)).start();}}});}
    }
    private void showQr(String code)throws Exception{
      BitMatrix matrix=new MultiFormatWriter().encode(code,BarcodeFormat.QR_CODE,420,420);
      int[] pixels=new int[420*420];for(int y=0;y<420;y++)for(int x=0;x<420;x++)pixels[y*420+x]=matrix.get(x,y)?0xff000000:0xffffffff;
      Bitmap bitmap=Bitmap.createBitmap(pixels,420,420,Bitmap.Config.ARGB_8888);
      runOnUiThread(()->{if(!closed){qr.setImageBitmap(bitmap);qr.setVisibility(View.VISIBLE);}});
    }
    private void startScanner(){rememberedCode=null;try{if(connection!=null)connection.close();}catch(Exception ignored){}scanning=true;connect.setEnabled(false);scanPanel.setVisibility(View.VISIBLE);show("وجه كاميرا الهاتف نحو رمز QR على شاشة السيارة");if(preview.getHolder().getSurface().isValid())openCamera(preview.getHolder());}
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
              .setPositiveButton("اتصال",(d,w)->{working=false;new Thread(()->probe(code)).start();})
              .setNegativeButton("الغاء",(d,w)->{working=false;connect.setEnabled(true);show("تم الغاء الاقتران");}).setCancelable(false).show();});
        }catch(ReaderException ignored){}
      });camera.startPreview();}catch(Exception e){releaseCamera();scanning=false;connect.setEnabled(true);scanPanel.setVisibility(View.GONE);show("تعذر فتح كاميرا الهاتف");}
    }
    private void releaseCamera(){if(camera!=null){try{camera.setPreviewCallback(null);camera.stopPreview();camera.release();}catch(Exception ignored){}camera=null;}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==21){startLocation();}if(request==22){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startScanner();else show("يلزم السماح بالكاميرا لمسح رمز السيارة");}}
    @Override protected void onResume(){super.onResume();active=true;startLocation();if(!BuildConfig.IS_CAR&&rememberedCode!=null&&!clientRunning){final String code=rememberedCode;new Thread(()->probe(code)).start();}}
    @Override protected void onPause(){super.onPause();releaseCamera();if(scanning){scanning=false;scanPanel.setVisibility(View.GONE);connect.setEnabled(true);}}
    @Override protected void onStop(){super.onStop();if(liveManager!=null){liveManager.removeUpdates(liveListener);liveManager=null;}if(!BuildConfig.IS_CAR){active=false;linked=false;if(companion!=null)companion.status("بانتظار استئناف التطبيق",false);try{if(connection!=null)connection.close();}catch(Exception ignored){}}}
    private void startLocation(){if(BuildConfig.IS_CAR||liveManager!=null||checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;try{liveManager=(LocationManager)getSystemService(LOCATION_SERVICE);liveManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,3000,0,liveListener);}catch(Exception ignored){liveManager=null;}}
    private JSONObject snapshot()throws Exception{
        JSONObject data=new JSONObject();data.put("type","PONG");
        Intent battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(battery!=null){int level=battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
          if(level>=0&&scale>0)data.put("battery",Math.round(level*100f/scale));
          data.put("charging",battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0);}
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
           checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED){
          try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=liveLocation;
            for(String provider:lm.getProviders(true)){Location l=lm.getLastKnownLocation(provider);if(l!=null&&(best==null||l.getElapsedRealtimeNanos()>best.getElapsedRealtimeNanos()))best=l;}
            if(best!=null){long age=(android.os.SystemClock.elapsedRealtimeNanos()-best.getElapsedRealtimeNanos())/1000000000L;
              if(age>=0&&age<=120){data.put("lat",best.getLatitude());data.put("lon",best.getLongitude());data.put("ageSeconds",age);if(age<=15&&best.hasSpeed())data.put("speedKmh",best.getSpeed()*3.6);}}
          }catch(SecurityException ignored){}
        }
        return data;
    }
    @Override protected void onDestroy(){closed=true;disconnect();if(dashboard!=null)dashboard.close();if(companion!=null)companion.close();releaseCamera();try{if(listener!=null)listener.close();}catch(Exception ignored){}super.onDestroy();}
}

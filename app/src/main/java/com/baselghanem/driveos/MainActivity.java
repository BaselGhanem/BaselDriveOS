package com.baselghanem.driveos;

import android.app.Activity;
import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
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
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24),dp(20),dp(24),dp(20));
        layout.setBackgroundColor(0xff0b1117);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        boolean wide=BuildConfig.IS_CAR && getResources().getConfiguration().screenWidthDp>=480;
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);scroll.addView(layout);setContentView(scroll);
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
        }else{
          Button maps=action("فتح الخرائط",false);left.addView(maps);
          maps.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0")).setPackage("com.google.android.apps.maps"));}catch(Exception ex){show("خرائط Google غير متاحة على الشاشة");}});
        }
        host.setOnClickListener(v->{host.setEnabled(false); new Thread(this::serve).start();});
        connect.setOnClickListener(v->{if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.CAMERA},22);else startScanner();});
        stop.setOnClickListener(v->{finish();});
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView label(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(TypedValue.COMPLEX_UNIT_SP,size);t.setTextColor(color);t.setPadding(0,dp(5),0,dp(6));if(size>=19)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button action(String value,boolean primary){Button b=new Button(this);b.setText(value);b.setTextColor(0xfff4fbfa);b.setTextSize(17);b.setAllCaps(false);b.setMinHeight(dp(52));b.setBackground(shape(primary?0xff087e80:0xff263640,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(9);b.setLayoutParams(p);return b;}
    private void show(String s){runOnUiThread(()->{if(!closed) status.setText(s);});}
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
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        String alias="drive-link";
        if(!ks.containsAlias(alias)){
          KeyPairGenerator g=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA,"AndroidKeyStore");
          g.initialize(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(2048).setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA512)
            .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1,KeyProperties.SIGNATURE_PADDING_RSA_PSS)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_PKCS1).build());g.generateKeyPair();
        }
        KeyManagerFactory km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());km.init(ks,null);
        SSLContext ctx=SSLContext.getInstance("TLS");ctx.init(km.getKeyManagers(),null,new SecureRandom());
        byte[] secret=new byte[16];new SecureRandom().nextBytes(secret);String token=hex(secret);
        String address=ip();
        listener=(SSLServerSocket)ctx.getServerSocketFactory().createServerSocket(PORT,4,InetAddress.getByName(address));
        listener.setEnabledProtocols(new String[]{"TLSv1.2"});listener.setSoTimeout(120000);
        if(closed){listener.close();return;}
        String code=address+":"+pin((X509Certificate)ks.getCertificate(alias))+":"+token;
        showQr(code);show("امسح الرمز من هاتفك خلال دقيقتين");
        try(SSLSocket s=(SSLSocket)listener.accept()){
          s.setSoTimeout(7000);s.startHandshake();
          DataInputStream in=new DataInputStream(s.getInputStream());
          DataOutputStream out=new DataOutputStream(s.getOutputStream());
          byte[] expected=("PING:"+token).getBytes("UTF-8");
          byte[] actual=new byte[expected.length];in.readFully(actual);
          if(!MessageDigest.isEqual(expected,actual))throw new SecurityException("Invalid pairing");
          out.writeUTF("OK");out.flush();
          JSONObject data=new JSONObject(in.readUTF());
          if(!"PONG".equals(data.optString("type")))throw new IOException("Invalid response");
          String battery=data.optInt("battery",-1)<0?"غير متاح":data.optInt("battery")+"%";
          String location=data.has("lat")?String.format(Locale.US,"%.4f, %.4f • %d ثانية",data.optDouble("lat"),data.optDouble("lon"),data.optLong("ageSeconds")):"غير متاح / غير مصرح";
          show("✓ تم الاتصال المشفر\nبطارية الهاتف: "+battery+"\nموقع الهاتف: "+location);
          out.writeUTF("DONE");out.flush();
        }
      }catch(Exception e){show("تعذر الاختبار: "+e.getClass().getSimpleName());}
      finally{try{if(listener!=null)listener.close();}catch(Exception ignored){};runOnUiThread(()->{if(!closed){host.setEnabled(true);connect.setEnabled(true);qr.setImageDrawable(null);qr.setVisibility(View.GONE);}});}
    }
    private void probe(String code){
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
        try(SSLSocket s=(SSLSocket)ctx.getSocketFactory().createSocket()){
          s.setEnabledProtocols(new String[]{"TLSv1.2"});s.connect(new InetSocketAddress(address,PORT),7000);s.setSoTimeout(7000);s.startHandshake();
          DataOutputStream out=new DataOutputStream(s.getOutputStream());out.write(("PING:"+p[2]).getBytes("UTF-8"));out.flush();
          DataInputStream in=new DataInputStream(s.getInputStream());
          if(!"OK".equals(in.readUTF()))throw new SecurityException("Not authenticated");
          out.writeUTF(snapshot().toString());out.flush();
          if(!"DONE".equals(in.readUTF()))throw new IOException("No acknowledgement");
          show("✓ تم الاتصال المشفر ومشاركة بيانات الهاتف مع السيارة");
        }
      }catch(Exception e){show("تعذر الاتصال: "+e.getClass().getSimpleName()+" - تحقق من الشبكة والرمز");}
      finally{runOnUiThread(()->{if(!closed){host.setEnabled(true);connect.setEnabled(true);qr.setImageDrawable(null);qr.setVisibility(View.GONE);}});}
    }
    private void showQr(String code)throws Exception{
      BitMatrix matrix=new MultiFormatWriter().encode(code,BarcodeFormat.QR_CODE,420,420);
      int[] pixels=new int[420*420];for(int y=0;y<420;y++)for(int x=0;x<420;x++)pixels[y*420+x]=matrix.get(x,y)?0xff000000:0xffffffff;
      Bitmap bitmap=Bitmap.createBitmap(pixels,420,420,Bitmap.Config.ARGB_8888);
      runOnUiThread(()->{if(!closed){qr.setImageBitmap(bitmap);qr.setVisibility(View.VISIBLE);}});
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
              .setPositiveButton("اتصال",(d,w)->{working=false;new Thread(()->probe(code)).start();})
              .setNegativeButton("الغاء",(d,w)->{working=false;connect.setEnabled(true);show("تم الغاء الاقتران");}).setCancelable(false).show();});
        }catch(ReaderException ignored){}
      });camera.startPreview();}catch(Exception e){releaseCamera();scanning=false;connect.setEnabled(true);scanPanel.setVisibility(View.GONE);show("تعذر فتح كاميرا الهاتف");}
    }
    private void releaseCamera(){if(camera!=null){try{camera.setPreviewCallback(null);camera.stopPreview();camera.release();}catch(Exception ignored){}camera=null;}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==22){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startScanner();else show("يلزم السماح بالكاميرا لمسح رمز السيارة");}}
    @Override protected void onPause(){super.onPause();releaseCamera();if(scanning){scanning=false;scanPanel.setVisibility(View.GONE);connect.setEnabled(true);}}
    private JSONObject snapshot()throws Exception{
        JSONObject data=new JSONObject();data.put("type","PONG");
        Intent battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(battery!=null){int level=battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
          if(level>=0&&scale>0)data.put("battery",Math.round(level*100f/scale));
          data.put("charging",battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0);}
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
           checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED){
          try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=null;
            for(String provider:lm.getProviders(true)){Location l=lm.getLastKnownLocation(provider);if(l!=null&&(best==null||l.getElapsedRealtimeNanos()>best.getElapsedRealtimeNanos()))best=l;}
            if(best!=null){long age=(android.os.SystemClock.elapsedRealtimeNanos()-best.getElapsedRealtimeNanos())/1000000000L;
              if(age>=0&&age<=120){data.put("lat",best.getLatitude());data.put("lon",best.getLongitude());data.put("ageSeconds",age);}}
          }catch(SecurityException ignored){}
        }
        return data;
    }
    @Override protected void onDestroy(){closed=true;releaseCamera();try{if(listener!=null)listener.close();}catch(Exception ignored){}super.onDestroy();}
}

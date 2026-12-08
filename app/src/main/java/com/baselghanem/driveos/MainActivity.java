package com.baselghanem.driveos;

import android.app.Activity;
import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.widget.*;
import android.graphics.Color;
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
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24,24,24,24);
        layout.setBackgroundColor(Color.rgb(12,19,27));
        ScrollView scroll=new ScrollView(this); scroll.addView(layout); setContentView(scroll);
        TextView title=new TextView(this); title.setText(BuildConfig.IS_CAR ? "BASEL DRIVE OS" : "BASEL DRIVE Companion"); title.setTextSize(32); title.setTextColor(0xff5eead4); layout.addView(title);
        TextView sub=new TextView(this); sub.setText("Designed by Basel Ghanem  •  اتصال محلي مشفر"); sub.setTextSize(18); layout.addView(sub);
        status=new TextView(this); status.setText("استخدم نفس شبكة Wi-Fi او نقطة الاتصال. اختبر والسيارة متوقفة."); status.setTextSize(18); status.setTextIsSelectable(true); layout.addView(status);
        host=new Button(this); host.setText("الهاتف: انشاء جلسة اقتران"); layout.addView(host);
        pair=new EditText(this); pair.setSingleLine(false); pair.setHint("رمز الاقتران من الهاتف"); layout.addView(pair);
        connect=new Button(this); connect.setText("السيارة: اختبار الاتصال"); layout.addView(connect);
        Button stop=new Button(this); stop.setText("انهاء الجلسة"); layout.addView(stop);
        host.setVisibility(BuildConfig.IS_CAR ? View.GONE : View.VISIBLE);
        pair.setVisibility(BuildConfig.IS_CAR ? View.VISIBLE : View.GONE);
        connect.setVisibility(BuildConfig.IS_CAR ? View.VISIBLE : View.GONE);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button diagnostics=new Button(this);diagnostics.setText("تشخيص الجهاز");layout.addView(diagnostics);
        diagnostics.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("تشخيص الجهاز")
          .setMessage(Diagnostics.report(this)).setPositiveButton("اغلاق",null)
          .setNeutralButton("مشاركة التقرير",(d,w)->startActivity(Diagnostics.shareIntent(this))).show());
        if(!BuildConfig.IS_CAR){
          Button permission=new Button(this);permission.setText("السماح بمشاركة الموقع (اختياري)");layout.addView(permission);
          permission.setOnClickListener(v->requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},21));
        }else{
          Button maps=new Button(this);maps.setText("فتح الخرائط");layout.addView(maps);
          maps.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0")).setPackage("com.google.android.apps.maps"));}catch(Exception ex){show("خرائط Google غير متاحة على الشاشة");}});
        }
        host.setOnClickListener(v->{host.setEnabled(false); connect.setEnabled(false); new Thread(this::serve).start();});
        connect.setOnClickListener(v->{String code=pair.getText().toString().trim(); host.setEnabled(false); connect.setEnabled(false); new Thread(()->probe(code)).start();});
        stop.setOnClickListener(v->{finish();});
    }
    private void show(String s){runOnUiThread(()->{if(!closed) status.setText(s);});}
    private static String hex(byte[] b){StringBuilder s=new StringBuilder(); for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
    private static String pin(X509Certificate c)throws Exception{return hex(MessageDigest.getInstance("SHA-256").digest(c.getEncoded()));}
    private static String ip()throws Exception{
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
        show("رمز الاقتران (صالح لدقيقتين):\n"+code);
        try(SSLSocket s=(SSLSocket)listener.accept()){
          s.setSoTimeout(7000);s.startHandshake();
          DataInputStream in=new DataInputStream(s.getInputStream());
          DataOutputStream out=new DataOutputStream(s.getOutputStream());
          byte[] expected=("PING:"+token).getBytes("UTF-8");
          byte[] actual=new byte[expected.length];in.readFully(actual);
          if(!MessageDigest.isEqual(expected,actual))throw new SecurityException("Invalid pairing");
          out.writeUTF(snapshot().toString());out.flush();show("✓ تم الاتصال المشفر والتحقق من رمز الاقتران");
        }
      }catch(Exception e){show("تعذر الاختبار: "+e.getClass().getSimpleName());}
      finally{try{if(listener!=null)listener.close();}catch(Exception ignored){};runOnUiThread(()->{if(!closed){host.setEnabled(true);connect.setEnabled(true);}});}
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
          JSONObject data=new JSONObject(new DataInputStream(s.getInputStream()).readUTF());
          if(!"PONG".equals(data.optString("type")))throw new IOException("Invalid response");
          String battery=data.optInt("battery",-1)<0?"غير متاح":data.optInt("battery")+"%";
          String location=data.has("lat")?String.format(Locale.US,"%.4f, %.4f • عمر القراءة %d ثانية",data.optDouble("lat"),data.optDouble("lon"),data.optLong("ageSeconds")):"غير متاح / غير مصرح";
          show("✓ الاتصال المحلي المشفر نجح\nبطارية الهاتف: "+battery+"\nموقع الهاتف: "+location);
        }
      }catch(Exception e){show("تعذر الاتصال: "+e.getClass().getSimpleName()+" - تحقق من الشبكة والرمز");}
      finally{runOnUiThread(()->{if(!closed){host.setEnabled(true);connect.setEnabled(true);}});}
    }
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
    @Override protected void onDestroy(){closed=true;try{if(listener!=null)listener.close();}catch(Exception ignored){}super.onDestroy();}
}

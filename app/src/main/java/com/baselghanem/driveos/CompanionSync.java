package com.baselghanem.driveos;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import javax.net.ssl.*;

/** User-started foreground session survives app switch and screen lock. */
public final class CompanionSync extends Service {
    private static final String CHANNEL="drive_pair_link";
    static final String STATUS="com.baselghanem.driveos.SYNC_STATUS";
    private volatile boolean alive, running;
    private volatile String code;
    private volatile SSLSocket socket;
    private volatile Location gps, network;
    private LocationManager lm;
    private Thread worker;
    private JSONArray apps;
    private long appsAt;
    private volatile String destinationResult="";
    private volatile long resultUntil;
    static volatile String status="بانتظار الاقتران";
    static volatile boolean linked;
    private static final Object PAIR_LOCK=new Object();
    private static final String PAUSED="drive_sync_paused";
    private static int generation;
    private volatile int ownGeneration;
    private final LocationListener locationListener=new LocationListener(){
        public void onLocationChanged(Location l){
            if(LocationManager.GPS_PROVIDER.equals(l.getProvider())) gps=l; else network=l;
        }
        public void onProviderEnabled(String p){}
        public void onProviderDisabled(String p){}
        public void onStatusChanged(String p,int state,Bundle b){}
    };

    @Override public IBinder onBind(Intent i){return null;}
    static void start(Context c,String pairingCode){
        if(pairingCode!=null)setting(c).edit().remove(PAUSED).apply();
        Intent i=new Intent(c,CompanionSync.class);
        if(pairingCode!=null)i.putExtra("code",pairingCode);
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);
    }
    private static SharedPreferences setting(Context c){return c.getSharedPreferences("drive_options",0);}
    static boolean paused(Context c){return setting(c).getBoolean(PAUSED,false);}
    static void resume(Context c){if(remembered(c)==null)return;setting(c).edit().remove(PAUSED).apply();start(c,null);}
    static void pause(Context c){
        synchronized(PAIR_LOCK){generation++;setting(c).edit().putBoolean(PAUSED,true).apply();}
        PhoneDestinations.cancel(c);
        c.stopService(new Intent(c,CompanionSync.class));
    }
    static void unpair(Context c){
        synchronized(PAIR_LOCK){generation++;setting(c).edit().remove(PAUSED).remove("paired_car").commit();}
        PhoneDestinations.cancel(c);
        c.stopService(new Intent(c,CompanionSync.class));
    }
    static String remembered(Context c){return setting(c).getString("paired_car",null);}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null&&RetainedPairing.pauseAction(i.getAction())){
            synchronized(PAIR_LOCK){generation++;setting(this).edit().putBoolean(PAUSED,true).apply();}
            stopSelf();
            return START_NOT_STICKY;
        }
        String scanned=i==null?null:i.getStringExtra("code");
        String candidate=RetainedPairing.candidate(scanned,code,remembered(this),paused(this));
        if(BuildConfig.IS_CAR||candidate==null){
            stopSelf();return START_NOT_STICKY;
        }
        boolean location=hasLocation();
        try{foreground(location);}catch(RuntimeException e){
            // OEM policy may deny a location foreground service while app is backgrounded.
            try{foreground(false);}catch(RuntimeException denied){report("افتح Companion لبدء المزامنة",false);stopSelf();return START_NOT_STICKY;}
            location=false;
        }
        if(location) startLocation();else stopLocation();
        synchronized(PAIR_LOCK){ownGeneration=generation;}
        alive=true;
        if(!candidate.equals(code)){code=candidate;closeSocket();}
        if(!running){running=true;worker=new Thread(this::loop,"drive-companion-sync");worker.start();}
        return START_STICKY;
    }
    private boolean hasLocation(){
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    private void foreground(boolean location){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"مزامنة Basel Drive",NotificationManager.IMPORTANCE_LOW));
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent tap=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,CompanionSync.class).setAction(RetainedPairing.PAUSE),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("BASEL DRIVE OS").setContentText("مزامنة السيارة تعمل").setContentIntent(tap).setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"ايقاف مؤقت",stop);
        if (Build.VERSION.SDK_INT>=34)
            startForeground(2304,b.build(),location?ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION:ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else if(Build.VERSION.SDK_INT>=29&&location)
            startForeground(2304,b.build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        else startForeground(2304,b.build());
    }
    private void startLocation(){
        if(lm!=null)return;
        lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        if(lm==null)return;
        for(String p:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER}){
            try{lm.requestLocationUpdates(p,2500,0,locationListener,Looper.getMainLooper());}
            catch(RuntimeException ignored){}
        }
    }
    private void stopLocation(){
        if(lm!=null){try{lm.removeUpdates(locationListener);}catch(RuntimeException ignored){}lm=null;}
        gps=null;network=null;
    }
    private void report(String s,boolean yes){
        if(s.equals(status)&&yes==linked)return;
        status=s;linked=yes;sendBroadcast(new Intent(STATUS).setPackage(getPackageName()));
    }
    private void closeSocket(){SSLSocket s=socket;if(s!=null)try{s.close();}catch(IOException ignored){}}
    @Override public void onTimeout(int startId,int fgsType){
        stopSelf();
    }
    @Override public void onDestroy(){
        alive=false;code=null;closeSocket();if(worker!=null)worker.interrupt();stopLocation();PhoneDestinations.cancel(this);report(paused(this)?"المزامنة متوقفة مؤقتا • الاقتران محفوظ":"بانتظار الاتصال",false);
        super.onDestroy();
    }
    private void loop(){
        String saved=null, previousCode=null;
        InetAddress recovered=null;
        boolean rediscover=false;
        try{
          while(alive){
            final String now=code;if(now==null)return;
            String[] p=now.split(":");
            if(!now.equals(previousCode)){previousCode=now;recovered=null;rediscover=false;}
            try{
              if(rediscover){
                InetAddress found=PairDiscovery.find(p[2]);
                if(found!=null)recovered=found;
              }
              InetAddress address=recovered!=null?recovered:InetAddress.getByName(p[0]);
              if(!PairDiscovery.local(address))throw new IOException("Local network only");
              final String activeAddress=address.getHostAddress()+":"+p[1]+":"+p[2];
              SSLContext ctx=SSLContext.getInstance("TLS");
              ctx.init(null,new TrustManager[]{new X509TrustManager(){
                public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
                public void checkClientTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{throw new java.security.cert.CertificateException();}
                public void checkServerTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{
                  try{if(c.length<1||!MainActivity.pin(c[0]).equals(p[1]))throw new SecurityException();}
                  catch(Exception e){throw new java.security.cert.CertificateException("Pairing certificate mismatch",e);}
                }
              }},new SecureRandom());
              try(SSLSocket s=(SSLSocket)ctx.getSocketFactory().createSocket()){
                socket=s;if(!alive||!now.equals(code))continue;s.setEnabledProtocols(new String[]{"TLSv1.2"});
                s.connect(new InetSocketAddress(address,28473),4000);s.setSoTimeout(8000);s.startHandshake();
                DataOutputStream out=new DataOutputStream(s.getOutputStream());
                DataInputStream in=new DataInputStream(s.getInputStream());
                out.write(("PING:"+p[2]).getBytes("UTF-8"));out.flush();
                if(!"OK".equals(in.readUTF()))throw new IOException("Not authenticated");
                if(!activeAddress.equals(saved)){
                    synchronized(PAIR_LOCK){
                        if(!alive||ownGeneration!=generation||!now.equals(code))continue;
                        if(!setting(this).edit().putString("paired_car",activeAddress).commit())
                            throw new IOException("Could not save pairing");
                        saved=activeAddress;
                    }
                }
                VoiceGuide voices=new VoiceGuide(this);
                VoiceSlot requestedVoice=null;
                while(alive&&now.equals(code)){
                  JSONObject frame=snapshot();
                  voices.addSnapshot(frame,requestedVoice);
                  if(frame.has("voiceClip")&&frame.toString().length()>21840){
                    // The UTF frame is capped at 65,535 modified-UTF bytes. The clip itself is ASCII.
                    String clip=frame.optString("voiceClip");
                    int worst=clip.length()+3*(frame.toString().length()-clip.length());
                    if(worst>65000){frame.remove("phoneApps");
                      if(clip.length()+3*(frame.toString().length()-clip.length())>65000)frame.remove("favorites");}
                  }
                  out.writeUTF(frame.toString());out.flush();String ack=in.readUTF();
                  requestedVoice=VoiceGuide.requested(ack);
                  String slot=FavoritePlaces.slot(ack);
                  boolean destination=slot!=null;
                  if(!"DONE".equals(ack)&&!"MAPS".equals(ack)&&!destination&&requestedVoice==null)throw new IOException("No acknowledgement");
                  if(destination){
                    final int acceptedGeneration=ownGeneration;
                    new Handler(Looper.getMainLooper()).post(()->{
                      if(!alive||!now.equals(code)||acceptedGeneration!=ownGeneration||s!=socket)return;
                      destinationResult=PhoneDestinations.launch(this,slot);
                      resultUntil=SystemClock.elapsedRealtime()+8500;
                    });
                  }
                  rediscover=false;
                  report("✓ اتصال مباشر • مزامنة مستمرة",true);
                  Thread.sleep(2500);
                }
              }
            }catch(InterruptedException stop){break;}
            catch(Exception retry){
              if(!alive)break;
              recovered=null;rediscover=true;
              report("بانتظار شاشة السيارة • جار اعادة الاتصال",false);
              Thread.sleep(2000);
            }finally{socket=null;}
          }
        }catch(InterruptedException ignored){}
        finally{running=false;}
    }
    private JSONObject snapshot() throws JSONException {
        JSONObject d=new JSONObject();d.put("type","PONG");
        Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(b!=null){
            int n=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1), max=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
            if(n>=0&&max>0)d.put("battery",Math.round(n*100f/max));
            d.put("charging",b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0);
        }
        if(!hasLocation()) d.put("gpsState","اذن الموقع غير مفعل على الهاتف");
        else {
            LocationManager manager=(LocationManager)getSystemService(LOCATION_SERVICE);
            Location best=null;
            boolean enabled=false;
            try{
                enabled=manager!=null&&(Build.VERSION.SDK_INT>=28?manager.isLocationEnabled():!manager.getProviders(true).isEmpty());
                if(enabled){
                    best=best(gps,network);
                    for(String p:manager.getProviders(true))best=best(best,manager.getLastKnownLocation(p));
                }
            }catch(RuntimeException ignored){}
            long age=age(best);
            if(!enabled)d.put("gpsState","الموقع مطفا على الهاتف");
            else if (best==null||age>600)d.put("gpsState","بانتظار قراءة موقع من الهاتف");
            else{
                d.put("lat",best.getLatitude());d.put("lon",best.getLongitude());d.put("ageSeconds",age);
                d.put("gpsState",age<=30?"موقع الهاتف":"اخر موقع معروف");
                if(age<=12&&best.hasSpeed()&&LocationManager.GPS_PROVIDER.equals(best.getProvider()))d.put("speedKmh",best.getSpeed()*3.6);
            }
        }
        boolean nav=MapsNavigation.allowed(this);
        d.put("navAccess",nav);d.put("destProtocol",true);
        d.put("hasHome",PhoneDestinations.has(this,"home"));d.put("hasWork",PhoneDestinations.has(this,"work"));
        d.put("favorites",PhoneDestinations.summaries(this));
        if(SystemClock.elapsedRealtime()<resultUntil)d.put("destResult",destinationResult);
        String[] route=nav?MapsNavigation.read():null;
        d.put("navActive",route!=null);
        if(nav&&MapsNavigation.arrival())d.put("navArrived",true);
        if(route!=null){
            PhoneDestinations.cancel(this);
            d.put("navTitle",route[0]);d.put("navDetail",route[1]);
        }
        if(getSharedPreferences("drive_options",0).getBoolean("share_apps",false))d.put("phoneApps",apps());
        return d;
    }
    private static long age(Location l){
        if(l==null)return Long.MAX_VALUE;
        long n=SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos();
        return n<0?Long.MAX_VALUE:n/1000000000L;
    }
    private static Location best(Location a,Location b){
        if(a==null)return b;if(b==null)return a;
        long delta=age(a)-age(b);
        if(delta>20)return b;if(delta< -20)return a;
        if(a.hasAccuracy()&&b.hasAccuracy()&&a.getAccuracy()!=b.getAccuracy())return a.getAccuracy()<b.getAccuracy()?a:b;
        return delta>0?b:a;
    }
    private JSONArray apps(){
        long t=SystemClock.elapsedRealtime();
        if(apps!=null&&t-appsAt<30000)return apps;
        TreeSet<String> labels=new TreeSet<>(java.text.Collator.getInstance());
        PackageManager pm=getPackageManager();
        for(ResolveInfo item:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
            if(item.activityInfo==null||getPackageName().equals(item.activityInfo.packageName))continue;
            String label=String.valueOf(item.loadLabel(pm)).trim();if(!label.isEmpty())labels.add(label.length()>64?label.substring(0,64):label);
        }
        JSONArray list=new JSONArray();for(String s:labels){if(list.length()>=180)break;list.put(s);}
        apps=list;appsAt=t;return list;
    }
}

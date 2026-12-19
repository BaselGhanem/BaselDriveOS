package com.baselghanem.driveos;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;

final class AppUpdater {
 private static final String BASE="https://raw.githubusercontent.com/BaselGhanem/BaselDriveOS/main/";
 private final Activity activity;
 private boolean checking, downloading;
 AppUpdater(Activity a){activity=a;}
 void check(boolean manual){
  if(checking||downloading)return;checking=true;
  new Thread(()->{
   try{
    JSONObject all=new JSONObject(readSmall(BASE+"updates-stable.json"+(manual?"?refresh="+System.currentTimeMillis():"")));
    JSONObject entry=all.getJSONObject(BuildConfig.IS_CAR?"automotive":"companion");
    int installed=activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).versionCode;
    if(entry.getInt("versionCode")>installed)activity.runOnUiThread(()->{
      if(activity.isFinishing())return;
      new AlertDialog.Builder(activity).setTitle("تحديث BASEL DRIVE OS")
      .setMessage("الاصدار "+entry.optString("versionName")+" متاح للتنزيل. ستبقى بياناتك محفوظة.")
      .setPositiveButton("تحديث الان",(d,w)->download(entry)).setNegativeButton("لاحقا",null).show();
    });
    else if(manual)toast("انت تستخدم اخر اصدار");
   }catch(Exception e){if(manual)toast("تعذر فحص التحديث. تحقق من الانترنت.");}
   finally{activity.runOnUiThread(()->checking=false);}
  }).start();
 }
 private String readSmall(String u)throws Exception{HttpURLConnection c=open(u);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))>=0){if(out.size()+n>16384)throw new IOException("Manifest too large");out.write(b,0,n);}return out.toString("UTF-8");}finally{c.disconnect();}}
 private HttpURLConnection open(String u)throws Exception{
  if(!u.startsWith(BASE))throw new SecurityException("Invalid update URL");
  HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setInstanceFollowRedirects(false);if(u.startsWith(BASE+"updates-stable.json")){c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache");}c.setConnectTimeout(10000);c.setReadTimeout(20000);if(c.getResponseCode()!=200){c.disconnect();throw new IOException("HTTP error");}return c;
 }
 private void download(JSONObject entry){
  if(downloading)return;downloading=true;toast("جاري تنزيل التحديث...");
  new Thread(()->{
   File temp=new File(activity.getCacheDir(),"unverified-update.apk"),dest=new File(activity.getCacheDir(),"verified-update.apk");
   try{
    String path=entry.getString("path");if(!path.matches("downloads/[0-9A-Za-z.-]+/BaselDriveOS-(Automotive|Companion)\\.apk"))throw new SecurityException();
    String role=BuildConfig.IS_CAR?"Automotive":"Companion";if(!path.endsWith(role+".apk"))throw new SecurityException();
    HttpURLConnection c=open(BASE+path);MessageDigest digest=MessageDigest.getInstance("SHA-256");
    try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(temp)){byte[] b=new byte[16384];int n,total=0;while((n=in.read(b))>=0){total+=n;if(total>50*1024*1024)throw new IOException("Too large");digest.update(b,0,n);out.write(b,0,n);}}finally{c.disconnect();}
    StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
    if(!hex.toString().equals(entry.getString("sha256")))throw new SecurityException("Hash mismatch");
    PackageManager pm=activity.getPackageManager();PackageInfo info=pm.getPackageArchiveInfo(temp.getAbsolutePath(),PackageManager.GET_SIGNATURES);
    if(info==null||!activity.getPackageName().equals(info.packageName)||info.versionCode!=entry.getInt("versionCode")||info.versionCode<=pm.getPackageInfo(activity.getPackageName(),0).versionCode)throw new SecurityException("Wrong APK");
    PackageInfo current=pm.getPackageInfo(activity.getPackageName(),PackageManager.GET_SIGNATURES);if(info.signatures==null||current.signatures==null||!java.util.Arrays.equals(info.signatures,current.signatures))throw new SecurityException("Wrong signature");
    if(dest.exists()&&!dest.delete())throw new IOException();if(!temp.renameTo(dest))throw new IOException();
    activity.runOnUiThread(()->install());
   }catch(Exception e){temp.delete();toast("تعذر تنزيل او التحقق من التحديث");}
   finally{activity.runOnUiThread(()->downloading=false);}
  }).start();
 }
 private void install(){
   if(activity.isFinishing())return;
   if(Build.VERSION.SDK_INT>=26&&!activity.getPackageManager().canRequestPackageInstalls()){
     new AlertDialog.Builder(activity).setTitle("السماح بتثبيت التحديث")
       .setMessage("اسمح لهذا التطبيق بتثبيت التحديثات من اعدادات اندرويد، ثم ارجع واضغط تثبيت التحديث.")
       .setPositiveButton("فتح الاعدادات",(d,w)->{try{activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));}catch(Exception ex){toast("افتح اعدادات التثبيت يدويا");}}).setNegativeButton("الغاء",null).show();return;
   }
   try{Uri uri=Uri.parse("content://"+activity.getPackageName()+".updates/update.apk");
     Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);activity.startActivity(i);
   }catch(Exception e){toast("تعذر فتح مثبت اندرويد");}
 }
 void resumeInstall(){File f=new File(activity.getCacheDir(),"verified-update.apk");try{PackageManager pm=activity.getPackageManager();PackageInfo archive=f.isFile()?pm.getPackageArchiveInfo(f.getAbsolutePath(),0):null;if(archive!=null&&activity.getPackageName().equals(archive.packageName)&&archive.versionCode>pm.getPackageInfo(activity.getPackageName(),0).versionCode){install();return;}}catch(Exception ignored){}f.delete();check(true);}
 private void toast(String s){activity.runOnUiThread(()->{if(!activity.isFinishing())Toast.makeText(activity,s,Toast.LENGTH_LONG).show();});}
}

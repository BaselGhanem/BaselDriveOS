package com.baselghanem.driveos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** First-party, editorial-only content. The local bank also works with no pairing or internet. */
final class DriveJokeFeed {
    private static final String URL="https://baselghanem.github.io/BaselDriveOS/jokes.json";
    private static final int MAX_BYTES=24_576;
    private static final long REFRESH_MS=60*60_000L,RETRY_MS=10*60_000L;
    private final SharedPreferences prefs;
    private volatile Bank bank;
    private long next;
    DriveJokeFeed(Context c){
        prefs=c.getSharedPreferences("drive_curated_jokes",Context.MODE_PRIVATE);
        try{bank=parse(prefs.getString("bank",""));}catch(Exception ignored){}
        long age=System.currentTimeMillis()-prefs.getLong("checked",0);
        next=SystemClock.elapsedRealtime()+(bank!=null&&age>=0?Math.max(0,REFRESH_MS-age):0);
    }
    String message(int day,int hour,int minute,int second){
        Bank active=bank;
        if(active==null)return DriveEncouragement.message(day,hour,minute,second);
        List<String> list=DriveEncouragement.isNight(hour)?active.night:active.day;
        return list.get(DriveEncouragement.index(day,hour,minute,second,list.size()));
    }
    synchronized void maybeRefresh(){
        long now=SystemClock.elapsedRealtime();
        if(now<next)return;
        next=now+REFRESH_MS;
        new Thread(this::refresh,"drive-curated-jokes").start();
    }
    private void refresh(){
        try{
            HttpURLConnection c=(HttpURLConnection)new URL(URL).openConnection();
            c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(5000);c.setReadTimeout(5000);
            c.setRequestProperty("Accept","application/json");
            try{
                if(c.getResponseCode()!=200)throw new IOException("Joke bank unavailable");
                try(InputStream stream=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                    byte[] b=new byte[2048];
                    int n;while((n=stream.read(b))!=-1){
                        if(bytes.size()+n>MAX_BYTES)throw new IOException("Joke bank too large");
                        bytes.write(b,0,n);
                    }
                    String content=bytes.toString("UTF-8");
                    Bank updated=parse(content);
                    prefs.edit().putString("bank",content).putLong("checked",System.currentTimeMillis()).apply();
                    bank=updated;
                }
            }finally{c.disconnect();}
        }catch(Exception ignored){synchronized(this){next=SystemClock.elapsedRealtime()+RETRY_MS;}}
    }
    static Bank parse(String content) throws Exception {
        JSONObject object=new JSONObject(content);
        return new Bank(entries(object.getJSONArray("day")),entries(object.getJSONArray("night")));
    }
    private static List<String> entries(JSONArray values) throws Exception {
        if(values.length()<3||values.length()>48)throw new IOException("Unexpected joke count");
        LinkedHashSet<String> result=new LinkedHashSet<>();
        for(int i=0;i<values.length();i++){
            Object value=values.get(i);if(!(value instanceof String))throw new IOException("Non-text joke");
            String line=((String)value).trim();
            if(line.length()<8||line.length()>114||line.matches(".*(?:[<>]|https?://|www\\.|[@]).*")
                    ||line.matches("(?s).*[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}].*"))
                throw new IOException("Non-displayable joke");
            result.add(line);
        }
        if(result.size()<3)throw new IOException("Too few unique jokes");
        return new ArrayList<>(result);
    }
    static final class Bank {
        final List<String> day,night;
        Bank(List<String> day,List<String> night){this.day=day;this.night=night;}
    }
}

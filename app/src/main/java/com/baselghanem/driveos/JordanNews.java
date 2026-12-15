package com.baselghanem.driveos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;

/** Fetch only the fixed public RSS URL. No location or pairing data sent. */
final class JordanNews {
    private static final long REFRESH=15*60_000L, RETRY=120_000L, EXPIRE=6*60*60_000L;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final SharedPreferences cache;
    private final Runnable changed;
    private long fetched,nextFetch;
    private boolean running,busy;
    private List<String> titles=Collections.emptyList();
    JordanNews(Context c,Runnable changed){
        this.changed=changed;cache=c.getSharedPreferences("jordan_news",Context.MODE_PRIVATE);
        fetched=cache.getLong("checked",0);
        try{
            JSONArray a=new JSONArray(cache.getString("headlines","[]"));List<String> saved=new ArrayList<>();
            for(int i=0;i<a.length()&&i<JordanNewsFeed.MAX_HEADLINES;i++)saved.add(a.getString(i));
            titles=saved;
        }catch(Exception ignored){}
    }
    List<String> visible(){
        long age=System.currentTimeMillis()-fetched;
        return age>=0&&age<=EXPIRE?titles:Collections.emptyList();
    }
    void start(){if(!running){running=true;changed.run();ui.post(pulse);}}
    void close(){running=false;ui.removeCallbacks(pulse);}
    private final Runnable pulse=new Runnable(){
        @Override public void run(){
            if(!running)return;
            long now=System.currentTimeMillis();
            if(!busy&&(now>=nextFetch||nextFetch-now>REFRESH)&&(now-fetched>=REFRESH||now<fetched||titles.isEmpty())){
                busy=true;new Thread(JordanNews.this::fetch,"drive-jordan-rss").start();
            }
            changed.run();ui.postDelayed(this,30_000);
        }
    };
    private void fetch(){
        List<String> result=Collections.emptyList();
        try{
            HttpURLConnection c=(HttpURLConnection)new URL(JordanNewsFeed.URL).openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(7000);c.setReadTimeout(7000);
            c.setRequestProperty("Accept","application/rss+xml, application/xml, text/xml");
            c.setRequestProperty("User-Agent","BaselDriveOS/1.0");
            try{
                if(c.getResponseCode()!=200)throw new IOException("RSS HTTP error");
                try(InputStream stream=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                    byte[] buffer=new byte[4096];
                    int n;while((n=stream.read(buffer))!=-1){
                        if(bytes.size()+n>JordanNewsFeed.LIMIT)throw new IOException("RSS too large");
                        bytes.write(buffer,0,n);
                    }
                    result=JordanNewsFeed.parse(bytes.toString("UTF-8"));
                }
            }finally{c.disconnect();}
        }catch(Exception ignored){}
        List<String> fresh=result;
        ui.post(()->{
            busy=false;if(!running)return;
            long now=System.currentTimeMillis();
            nextFetch=now+(fresh.isEmpty()?RETRY:REFRESH);
            if(!fresh.isEmpty()){
                titles=fresh;fetched=now;
                cache.edit().putString("headlines",new JSONArray(fresh).toString()).putLong("checked",now).apply();
            }
            changed.run();
        });
    }
}

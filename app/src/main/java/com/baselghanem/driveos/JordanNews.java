package com.baselghanem.driveos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Revalidate the fixed publisher feed. No location or pairing data sent. */
final class JordanNews {
    private static final long EXPIRE=6*60*60_000L;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final SharedPreferences cache;
    private final Runnable changed;
    private long fetched,nextFetch;
    private int failures;
    private boolean running,busy;
    private String etag,modified;
    private List<NewsArticle> titles=Collections.emptyList();
    JordanNews(Context c,Runnable changed){
        this.changed=changed;cache=c.getSharedPreferences("jordan_news",Context.MODE_PRIVATE);
        fetched=cache.getLong("checked",0);
        etag=cache.getString("etag","");modified=cache.getString("modified","");
        try{
            JSONArray a=new JSONArray(cache.getString("articles_v2","[]"));List<NewsArticle> saved=new ArrayList<>();
            for(int i=0;i<a.length()&&i<JordanNewsFeed.MAX_HEADLINES;i++){
                JSONObject article=a.getJSONObject(i);String url=article.getString("url");
                if(JordanNewsFeed.local(url))saved.add(new NewsArticle(article.getString("title"),url,article.optString("excerpt")));
            }
            titles=saved;
        }catch(Exception ignored){}
    }
    List<NewsArticle> visible(){
        long age=System.currentTimeMillis()-fetched;
        return age>=0&&age<=EXPIRE?titles:Collections.emptyList();
    }
    void start(){
        if(running)return;
        running=true;
        long age=System.currentTimeMillis()-fetched;
        nextFetch=SystemClock.elapsedRealtime()+(titles.isEmpty()||age<0?0:Math.max(0,NewsRefreshTiming.REFRESH_MS-age));
        changed.run();ui.post(pulse);
    }
    void close(){running=false;ui.removeCallbacks(pulse);}
    private final Runnable pulse=new Runnable(){
        @Override public void run(){
            if(!running)return;
            long now=SystemClock.elapsedRealtime();
            if(!busy&&now>=nextFetch){
                busy=true;
                String knownTag=titles.isEmpty()?"":etag,knownModified=titles.isEmpty()?"":modified;
                new Thread(()->fetch(knownTag,knownModified),"drive-jordan-rss").start();
            }
            changed.run();
            ui.postDelayed(this,busy?30_000:Math.max(50,Math.min(30_000,nextFetch-now)));
        }
    };
    private static String header(HttpURLConnection c,String name){
        String v=c.getHeaderField(name);
        return v==null||v.length()>240||v.indexOf('\r')>=0||v.indexOf('\n')>=0?"":v;
    }
    private void fetch(String knownTag,String knownModified){
        List<NewsArticle> result=Collections.emptyList();
        String serverTag="",serverModified="";
        long requested=0;
        boolean unchanged=false;
        try{
            HttpURLConnection c=(HttpURLConnection)new URL(JordanNewsFeed.URL).openConnection();
            c.setUseCaches(false);c.setInstanceFollowRedirects(false);c.setConnectTimeout(7000);c.setReadTimeout(7000);
            c.setRequestProperty("Accept","application/rss+xml, application/xml, text/xml");
            c.setRequestProperty("User-Agent","BaselDriveOS/1.0");
            if(!knownTag.isEmpty())c.setRequestProperty("If-None-Match",knownTag);
            if(!knownModified.isEmpty())c.setRequestProperty("If-Modified-Since",knownModified);
            try{
                int status=c.getResponseCode();
                requested=NewsRefreshTiming.retryAfter(c.getHeaderField("Retry-After"));
                if(status==304)unchanged=!knownTag.isEmpty()||!knownModified.isEmpty();
                else if(status==200){
                    serverTag=header(c,"ETag");serverModified=header(c,"Last-Modified");
                    try(InputStream stream=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                        byte[] buffer=new byte[4096];
                        int n;while((n=stream.read(buffer))!=-1){
                            if(bytes.size()+n>JordanNewsFeed.LIMIT)throw new IOException("RSS too large");
                            bytes.write(buffer,0,n);
                        }
                        result=JordanNewsFeed.articles(bytes.toString("UTF-8"));
                    }
                }
            }finally{c.disconnect();}
        }catch(Exception ignored){}
        List<NewsArticle> fresh=result;
        boolean notModified=unchanged;
        String newTag=serverTag,newModified=serverModified;
        long wait=requested;
        ui.post(()->{
            busy=false;if(!running)return;
            boolean ok=!fresh.isEmpty()||notModified&&!titles.isEmpty();
            failures=ok?0:Math.min(4,failures+1);
            nextFetch=SystemClock.elapsedRealtime()+NewsRefreshTiming.afterResult(ok,failures,wait);
            if(ok){
                fetched=System.currentTimeMillis();
                SharedPreferences.Editor edit=cache.edit().putLong("checked",fetched);
                if(!fresh.isEmpty()){
                    titles=fresh;etag=newTag;modified=newModified;
                    JSONArray saved=new JSONArray();
                    for(NewsArticle article:fresh){
                        JSONObject item=new JSONObject();
                        try{item.put("title",article.title).put("url",article.url).put("excerpt",article.excerpt);saved.put(item);}
                        catch(org.json.JSONException ignored){}
                    }
                    edit.putString("articles_v2",saved.toString()).remove("headlines").putString("etag",etag).putString("modified",modified);
                }
                edit.apply();
            }
            ui.removeCallbacks(pulse);ui.post(pulse);
        });
    }
}

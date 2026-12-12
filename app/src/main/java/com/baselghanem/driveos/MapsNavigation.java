package com.baselghanem.driveos;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Opt-in. Only reads live Google Maps navigation notifications, no other app content. */
public final class MapsNavigation extends NotificationListenerService {
    private static final String MAPS = "com.google.android.apps.maps";
    static volatile MapsNavigation service;

    @Override public void onListenerConnected() { service=this; }
    @Override public void onListenerDisconnected() { if(service==this) service=null; }
    @Override public void onDestroy() { if(service==this) service=null; super.onDestroy(); }

    static boolean allowed(Context c) {
        if (!c.getSharedPreferences("drive_options",0).getBoolean("maps_navigation",false)) return false;
        String enabled=Settings.Secure.getString(c.getContentResolver(),"enabled_notification_listeners");
        if(enabled==null) return false;
        ComponentName ours=new ComponentName(c,MapsNavigation.class);
        for(String flat:enabled.split(":")) if(ours.equals(ComponentName.unflattenFromString(flat))) return true;
        return false;
    }
    static String[] read() {
        MapsNavigation active=service;
        if(active==null) return null;
        try {
            // Query only Maps notifications from the platform's active notification set.
            StatusBarNotification[] current=active.getActiveNotifications();
            if(current==null) return null;
            StatusBarNotification best=null;
            for(StatusBarNotification sbn:current) {
                if(!MAPS.equals(sbn.getPackageName())) continue;
                Notification n=sbn.getNotification();
                if(n==null || (n.flags&Notification.FLAG_ONGOING_EVENT)==0) continue;
                String channel=android.os.Build.VERSION.SDK_INT>=26 ? n.getChannelId() : null;
                if(!"navigation".equals(n.category) &&
                    (channel==null || !channel.toLowerCase(java.util.Locale.ROOT).contains("navigation"))) continue;
                if(best==null || sbn.getPostTime()>best.getPostTime()) best=sbn;
            }
            if(best==null) return null;
            Bundle b=best.getNotification().extras;
            if(b==null) return null;
            String title=clean(b.getCharSequence(Notification.EXTRA_TITLE));
            String text=clean(b.getCharSequence(Notification.EXTRA_TEXT));
            String big=clean(b.getCharSequence(Notification.EXTRA_BIG_TEXT));
            if(text.isEmpty()||TurnCue.read(title,text)==null&&TurnCue.read(title,big)!=null)text=big;
            String sub=clean(b.getCharSequence(Notification.EXTRA_SUB_TEXT));
            if(!sub.isEmpty() && !text.contains(sub)) text=text.isEmpty()?sub:text+"  •  "+sub;
            return title.isEmpty() && text.isEmpty() ? null : new String[]{title,text};
        }catch(RuntimeException ignored){return null;}
    }
    private static String clean(CharSequence x){
        if(x==null)return "";
        String v=x.toString().replaceAll("[\\p{Cntrl}\\s]+"," ").trim();
        return v.length()>145?v.substring(0,145):v;
    }
}
